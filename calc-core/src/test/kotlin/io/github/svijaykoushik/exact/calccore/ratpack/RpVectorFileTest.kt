package io.github.svijaykoushik.exact.calccore.ratpack

import io.github.svijaykoushik.exact.calccore.vectors.VectorFormatException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class RpVectorFileTest {
    private fun row(vararg c: String) = c.joinToString("\t")
    private val prov = "oracle abc seed 1"
    private val good = row("r/1", "10/32,16/64", "addnum", "10", "128", "+:0:1,2 -:1:ff", "+:0:3", prov)

    private fun failure(text: String): String =
        try {
            RpVectorFile.parse(text, "t.tsv")
            fail("expected VectorFormatException")
            ""
        } catch (e: VectorFormatException) {
            e.message!!
        }

    @Test
    fun parsesWellFormedVector() {
        val v = RpVectorFile.parse("# c\n$good\n", "t.tsv").single()
        assertEquals(listOf(10 to 32, 16 to 64), v.history)
        assertEquals("addnum", v.op)
        assertEquals(10L, v.radix)
        assertEquals(128, v.precision)
        assertEquals(listOf("+:0:1,2", "-:1:ff"), v.operands)
        assertEquals("+:0:3", v.expected)
    }

    @Test
    fun emptyHistoryAndRationalOperands() {
        val v = RpVectorFile.parse(row("r/2", "", "addrat", "10", "128", "+:0:1|+:0:3 +:0:1|+:0:6", "+:0:9|+:0:12", prov), "t.tsv").single()
        assertTrue(v.history.isEmpty())
        assertEquals("+:0:1|+:0:3", v.operands[0])
    }

    @Test
    fun malformedRawOperandsAreRejectedNamingTheVector() {
        for (bad in listOf("+:0:100000000", "+:0:zz", "*:0:1", "+:x:1", "+:0:1,", "+0:1")) {
            val msg = failure(row("r/3", "", "zernum", "10", "128", bad, "true", prov))
            assertTrue("$bad -> $msg", "r/3" in msg && "operand 1" in msg)
        }
    }

    @Test
    fun structuralProblemsAreRejected() {
        assertTrue(failure(row("r/4", "", "nosuchop", "10", "128", "", "x", prov)).contains("unknown operation"))
        assertTrue(failure(row("r/5", "", "zernum", "10", "128", "+:0:1 +:0:1", "true", prov)).contains("operands"))
        assertTrue(failure(row("r/6", "10", "zernum", "10", "128", "+:0:1", "true", prov)).contains("history"))
        assertTrue(failure(row("r/7", "", "zernum", "10", "128", "+:0:1", "true", "elsewhere")).contains("provenance"))
        assertTrue(failure(row("r/8", "", "zernum", "10", "128", "+:0:1")).contains("fields"))
        assertTrue(failure("$good\n$good").contains("duplicate"))
        assertTrue(failure(row("r/9", "", "numpowi32", "10", "128", "+:0:1 x", "+:0:1", prov)).contains("int"))
    }

    @Test
    fun rawCodecRoundTripsAndKeepsUnsignedLimbs() {
        val n = RawCodec.number("-:-2:ff2583a0,0,7fffffff")
        assertEquals(-1, n.sign)
        assertEquals(-2, n.exp)
        assertEquals(3, n.cdigit)
        assertEquals(0xff2583a0L, n.limb(0))
        assertEquals("-:-2:ff2583a0,0,7fffffff", n.toString())
        assertEquals("+:0:1|+:0:3", RawCodec.rat("+:0:1|+:0:3").toString())
    }

    @Test
    fun replayReportsMismatchesAndErrorCodes() {
        val vs = RpVectorFile.parse(
            row("r/10", "", "zernum", "10", "128", "+:0:0", "true", prov) + "\n" +
                row("r/11", "", "divrat", "10", "128", "+:0:1|+:0:1 +:0:0|+:0:1", "throw:0x80000000", prov),
            "t.tsv",
        )
        val engine = RpEngine { v -> if (v.op == "zernum") "false" else throw CalcException(CalcError.DIVIDEBYZERO) }
        val m = RpReplay.replay(vs, engine).single()
        assertEquals("r/10", m.id)
        assertEquals("true", m.expected)
        assertEquals("false", m.actual)
    }
}
