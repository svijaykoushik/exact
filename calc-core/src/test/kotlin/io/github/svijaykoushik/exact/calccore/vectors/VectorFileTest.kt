package io.github.svijaykoushik.exact.calccore.vectors

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class VectorFileTest {
    private fun line(vararg cells: String) = cells.joinToString("\t")
    private val good = line("t/1", "basic", "Command1 CommandADD", "3", "1 + 2=", "ok", "oracle abc")

    private fun failure(text: String): String =
        try {
            VectorFile.parse(text, "t.tsv")
            fail("expected VectorFormatException")
            ""
        } catch (e: VectorFormatException) {
            e.message!!
        }

    @Test
    fun parsesWellFormedVector() {
        val v = VectorFile.parse("# comment\n\n$good\n", "t.tsv").single()
        assertEquals(Vector("t/1", "basic", listOf("Command1", "CommandADD"), "3", "1 + 2=", false, "oracle abc"), v)
    }

    @Test
    fun notAssertedMarkersBecomeNull() {
        val v = VectorFile.parse(line("t/2", "scientific", "", "0", "@", "@", "upstream-test X"), "t.tsv").single()
        assertNull(v.expression)
        assertNull(v.error)
        assertTrue(v.commands.isEmpty())
    }

    @Test
    fun escapesAreDecodedAndNonAsciiIsLiteral() {
        val v = VectorFile.parse(line("t/3", "basic", "Command1", "a\\tb\\n\\\\", "1 ÷ 3=", "ok", "oracle x"), "t.tsv").single()
        assertEquals("a\tb\n\\", v.primary)
        assertEquals("1 ÷ 3=", v.expression)
    }

    @Test
    fun badEscapeIsRejectedNamingVectorAndField() {
        val msg = failure(line("t/4", "basic", "Command1", "a\\qb", "x", "ok", "oracle x"))
        assertTrue(msg, "t/4" in msg && "primary" in msg)
    }

    @Test
    fun missingFieldIsRejectedNamingVectorAndField() {
        val msg = failure(line("t/5", "basic", "Command1", "3", "x"))
        assertTrue(msg, "t/5" in msg && "'error'" in msg)
    }

    @Test
    fun missingProvenanceIsRejected() {
        val msg = failure(line("t/6", "basic", "Command1", "3", "x", "ok", ""))
        assertTrue(msg, "t/6" in msg && "provenance" in msg)
    }

    @Test
    fun unrecognisedProvenanceIsRejected() {
        assertTrue(failure(line("t/7", "basic", "Command1", "3", "x", "ok", "somewhere")).contains("provenance"))
    }

    @Test
    fun duplicateIdIsRejected() {
        val msg = failure("$good\n$good")
        assertTrue(msg, "duplicate" in msg && "t/1" in msg)
    }

    @Test
    fun unknownModeAndBadErrorFlagAreRejected() {
        assertTrue(failure(line("t/8", "weird", "", "0", "x", "ok", "oracle x")).contains("mode"))
        assertTrue(failure(line("t/9", "basic", "", "0", "x", "maybe", "oracle x")).contains("error flag"))
    }

    @Test
    fun unknownCommandNameIsRejected() {
        val vectors = VectorFile.parse(good, "t.tsv")
        try {
            VectorFile.checkCommands(vectors, mapOf("Command1" to 131))
            fail("expected VectorFormatException")
        } catch (e: VectorFormatException) {
            assertTrue(e.message, "CommandADD" in e.message!!)
        }
    }

    @Test
    fun attributionHeaderIsRequired() {
        VectorFile.checkAttribution("# Copyright (c) Microsoft Corporation. All rights reserved.\n# Licensed under the MIT License.\n", "t")
        try {
            VectorFile.checkAttribution("# nothing here\n", "t")
            fail("expected VectorFormatException")
        } catch (e: VectorFormatException) {
            assertTrue(e.message, "Microsoft" in e.message!!)
        }
    }

    @Test
    fun replayComparesExactlyAndReportsMismatches() {
        val v = VectorFile.parse(good, "t.tsv")
        assertTrue(VectorReplay.replay(v) { _, _ -> VectorResult("3", "1 + 2=", false) }.isEmpty())
        // Differs in the last digit only: exact comparison must catch it.
        val third = VectorFile.parse(line("t/10", "basic", "Command1", "0.3333333333333333", "@", "@", "oracle x"), "t.tsv")
        val m = VectorReplay.replay(third) { _, _ -> VectorResult("0.3333333333333334", "", false) }.single()
        assertEquals(Mismatch("t/10", "primary", "0.3333333333333333", "0.3333333333333334"), m)
        assertTrue(m.toString().contains("t/10"))
    }

    @Test
    fun callbacksColumnIsOptionalAndDeclaredInTheHeader() {
        val header = "# columns: id | mode | commands | primary | expression | error | provenance | callbacks (TAB-separated)\n"
        val v = VectorFile.parse(header + line("t/5", "basic", "Command1", "1", "", "ok", "oracle x", "maxdigits=0 binop=0 input=1 norparen=0 parens=0"), "t.tsv").single()
        assertEquals("maxdigits=0 binop=0 input=1 norparen=0 parens=0", v.callbacks)
        assertNull(VectorFile.parse(good, "t.tsv").single().callbacks)
    }

    @Test
    fun declaredCallbacksColumnMustBeGivenForEveryVector() {
        val header = "# columns: id | mode | commands | primary | expression | error | provenance | callbacks (TAB-separated)\n"
        val msg = failure(header + good)
        assertTrue(msg, "t/1" in msg && "callbacks" in msg)
    }

    private val ops = mapOf("MemorizeNumber" to "none", "MemorizedNumberLoad" to "index", "HistoryLoadMode" to "flag")

    private fun opFailure(token: String): String {
        val v = VectorFile.parse(line("t/op", "basic", token, "0", "@", "ok", "oracle x"), "t.tsv")
        return try {
            VectorFile.checkCommands(v, mapOf("Command1" to 131), ops)
            ""
        } catch (e: VectorFormatException) {
            e.message!!
        }
    }

    @Test
    fun managerOperationsAreAcceptedWithTheirArguments() {
        assertEquals("", opFailure("Command1 MemorizeNumber MemorizedNumberLoad:1 HistoryLoadMode:0"))
    }

    @Test
    fun managerOperationWithBadArgumentIsRejectedAndNamesTheVector() {
        val bad = opFailure("MemorizedNumberLoad:x")
        assertTrue(bad, "t/op" in bad && "numeric" in bad)
        assertTrue(opFailure("MemorizedNumberLoad").contains("numeric"))
        assertTrue(opFailure("MemorizeNumber:1").contains("no argument"))
        assertTrue(opFailure("MemorizedNumberLoad:-1").contains("numeric"))
        assertTrue(opFailure("Nonsense:1").contains("unknown"))
    }

    @Test
    fun stateColumnIsParsedAfterCallbacksAndNeedsThem() {
        val header = "# columns: id | mode | commands | primary | expression | error | provenance | callbacks | state (TAB-separated)\n"
        val v = VectorFile.parse(header + line("t/s", "basic", "Command1", "1", "@", "ok", "oracle x") + "\tinput=1\tmemory=1", "t.tsv").single()
        assertEquals("input=1", v.callbacks)
        assertEquals("memory=1", v.state)
        try {
            VectorFile.parse("# columns: id | mode | commands | primary | expression | error | provenance | state (TAB)\n", "t.tsv")
            fail("expected VectorFormatException")
        } catch (e: VectorFormatException) {
            assertTrue(e.message, "callbacks" in e.message!!)
        }
    }

    @Test
    fun separatorsAreReadFromTheHeader() {
        val s = VectorFile.separators("# x\n# separators: decimal=, thousand=. grouping=3;2;0\n", "t.tsv")!!
        assertEquals(',', s.decimal)
        assertEquals('.', s.thousand)
        assertEquals("3;2;0", s.grouping)
        assertEquals(null, VectorFile.separators("# x\n", "t.tsv"))
    }

    @Test
    fun invalidSeparatorDeclarationsNameFileAndLine() {
        for (bad in listOf("grouping=3;2", "grouping=3;x;0", "decimal=,, thousand=. grouping=3;0", "decimal= thousand=. grouping=3;0")) {
            val text = "# a\n# separators: " + (if (bad.startsWith("grouping")) "decimal=, thousand=. $bad" else bad) + "\n"
            try {
                VectorFile.separators(text, "t.tsv")
                fail("expected failure for $bad")
            } catch (e: VectorFormatException) {
                assertTrue(e.message, e.message!!.startsWith("t.tsv:2:"))
            }
        }
    }

    @Test
    fun twoDeclarationsAreRejected() {
        val d = "# separators: decimal=, thousand=. grouping=3;0\n"
        try { VectorFile.separators(d + d, "t.tsv"); fail("expected failure") } catch (e: VectorFormatException) { assertTrue(e.message, "twice" in e.message!!) }
    }
}
