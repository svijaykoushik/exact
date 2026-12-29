// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/Calculator.Tests/CopyPasteManagerTests.cs

package io.github.svijaykoushik.exact.calccore.paste

import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.calccore.vectors.TestVectors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Upstream's `CopyPasteManagerTests`: the list-driven tests are replayed from `testdata/paste-upstream.tsv` (extracted
 * by `tools/oracle/extract_paste.py`), the others are transcribed here with their data. No C# was run; the expected
 * values are what the upstream tests assert.
 */
class PasteUpstreamTest {
    private val en = LocalizationSettings()
    private val cp = CopyPasteValidator
    private val noop = "NoOp"
    private fun unescape(s: String) = s.replace("\\r", "\r").replace("\\n", "\n").replace("\\t", "\t").replace("\\\\", "\\")

    @Test fun listDrivenCasesOfTheUpstreamFile() {
        val lines = java.io.File(System.getProperty("testdata.dir"), "paste-upstream.tsv").readText(Charsets.UTF_8).split("\n")
        val failures = ArrayList<String>()
        var n = 0
        for (line in lines) {
            if (line.isEmpty() || line.startsWith("#")) continue
            val c = line.split("\t")
            check(c.size == 7) { "bad line: $line" }
            val input = unescape(c[5])
            val mode = ViewMode.valueOf(c[1])
            val group = if (c[2] == "-") CopyPasteValidator.groupTypeOf(mode) else CategoryGroupType.valueOf(c[2])
            val got = cp.validatePasteExpression(input, mode, group, NumberBase.valueOf(c[3]), BitLength.valueOf(c[4]), en)
            val want = if (c[6] == "accept") input else noop
            n++
            if (got != want) failures.add("${c[0]}: ${c[5]} -> $got, want $want")
        }
        assertTrue("$n cases, ${failures.size} differ: ${failures.take(15)}", failures.isEmpty() && n == 855)
    }

    @Test fun errorStates() {
        fun v(s: String, mode: ViewMode, group: CategoryGroupType) = cp.validatePasteExpression(s, mode, group, NumberBase.Unknown, BitLength.Unknown, en)
        var tooLong = "-1234567".repeat(CopyPasteValidator.MAX_PASTEABLE_LENGTH / 8)
        assertEquals(tooLong, v(tooLong, ViewMode.Standard, CategoryGroupType.Calculator))
        tooLong += "1"
        assertEquals(noop, v(tooLong, ViewMode.Standard, CategoryGroupType.Calculator))
        assertEquals(noop, v("", ViewMode.Standard, CategoryGroupType.Calculator))
        assertEquals(noop, v("1a23f456", ViewMode.Standard, CategoryGroupType.Calculator))
        assertEquals(noop, v("123", ViewMode.None, CategoryGroupType.None))
    }

    @Test fun scientificNeedsANumericOperand() {
        for (c in listOf("", "   ", "+", "-")) assertEquals(c, noop, cp.validatePasteExpression(c, ViewMode.Scientific, NumberBase.Unknown, BitLength.Unknown, en))
    }

    @Test fun scientificAllowsTerminalOperators() {
        for (c in listOf("50%", "1+")) assertEquals(c, cp.validatePasteExpression(c, ViewMode.Scientific, NumberBase.Unknown, BitLength.Unknown, en))
    }

    @Test fun scientificRejectsDigitsTheCalculatorDoesNotSupport() {
        for (c in listOf("\uFF11", "1+\uFF11", "1e+\uFF11")) assertEquals(c, noop, cp.validatePasteExpression(c, ViewMode.Scientific, NumberBase.Unknown, BitLength.Unknown, en))
    }

    @Test fun binaryZeroWithSuffixRemainsValid() =
        assertEquals("0b", cp.validatePasteExpression("0b", ViewMode.Programmer, NumberBase.Bin, BitLength.Byte, en))

    @Test fun extractOperands() {
        assertEquals(listOf("123456"), cp.extractOperands("123456", ViewMode.Standard))
        assertEquals(listOf("123^456"), cp.extractOperands("123^456", ViewMode.Standard))
        for (op in "+-*/") assertEquals(listOf("123", "456"), cp.extractOperands("123${op}456", ViewMode.Standard))
        assertEquals(listOf("123e456"), cp.extractOperands("123e456", ViewMode.Standard))
        assertEquals(listOf("123e4567"), cp.extractOperands("123e4567", ViewMode.Standard))
        assertEquals(listOf("((45)", "(-30))"), cp.extractOperands("((45)+(-30))", ViewMode.Scientific))
    }

    @Test fun extractOperandsErrors() {
        var e = "+1".repeat(CopyPasteValidator.MAX_OPERAND_COUNT)
        assertEquals(100, cp.extractOperands(e, ViewMode.Standard).size)
        e += "+1"
        assertEquals(0, cp.extractOperands(e, ViewMode.Standard).size)
        assertEquals(1, cp.extractOperands("12e9999", ViewMode.Standard).size)
        assertEquals(0, cp.extractOperands("12e10000", ViewMode.Standard).size)
    }

    private fun match(ops: List<String>, mode: ViewMode, group: CategoryGroupType, base: NumberBase = NumberBase.Unknown, bits: BitLength = BitLength.Unknown) =
        cp.expressionRegExMatch(ops, mode, group, base, bits)

    @Test fun expressionRegExMatch() {
        val calc = CategoryGroupType.Calculator
        val u = NumberBase.Unknown
        assertFalse(match(emptyList(), ViewMode.Standard, calc))
        assertFalse(match(listOf("123"), ViewMode.None, calc))
        assertFalse(match(listOf("123"), ViewMode.Currency, CategoryGroupType.None))
        assertFalse(match(listOf("12345678901234567"), ViewMode.Standard, calc))
        assertFalse(match(listOf("123456789012345678901234567890123"), ViewMode.Scientific, calc))
        assertFalse(match(listOf("12345678901234567"), ViewMode.None, CategoryGroupType.Converter))
        assertFalse(match(listOf("11111111111111111"), ViewMode.Programmer, calc, NumberBase.Hex, BitLength.QWord))
        assertFalse(match(listOf("12345678901234567890"), ViewMode.Programmer, calc, NumberBase.Dec, BitLength.QWord))
        assertFalse(match(listOf("11111111111111111111111"), ViewMode.Programmer, calc, NumberBase.Oct, BitLength.QWord))
        assertFalse(match(listOf("1" + "0".repeat(64)), ViewMode.Programmer, calc, NumberBase.Bin, BitLength.QWord))
        assertFalse(match(listOf("9223372036854775808"), ViewMode.Programmer, calc, NumberBase.Dec, BitLength.QWord))
        assertTrue(match(listOf("(".repeat(20) + "123" + ")".repeat(20)), ViewMode.Scientific, calc, u))
        assertTrue(match(listOf("9223372036854775807"), ViewMode.Programmer, calc, NumberBase.Dec, BitLength.QWord))
        assertTrue(match(listOf("-9223372036854775808"), ViewMode.Programmer, calc, NumberBase.Dec, BitLength.QWord))
        assertTrue(match(listOf("123", "456"), ViewMode.Standard, calc))
        assertTrue(match(listOf("123", "1e23"), ViewMode.Standard, calc))
        assertFalse(match(listOf("123", "fab10"), ViewMode.Standard, calc))
        assertTrue(match(listOf("1.23e+456", "1.23e456", ".23e+456", "123e-456", "12e2", "12e+2", "12e-2", "-12e2", "-12e+2", "-12e-2"), ViewMode.Scientific, calc))
        assertFalse(match(listOf("123", "12345678901234567"), ViewMode.Standard, calc))
        assertFalse(match(listOf("123", "9223372036854775808"), ViewMode.Programmer, calc, NumberBase.Dec, BitLength.QWord))
    }

    @Test fun getMaxOperandLengthAndValue() {
        fun r(mode: ViewMode, g: CategoryGroupType, b: NumberBase, l: BitLength) = cp.getMaxOperandLengthAndValue(mode, g, b, l)
        assertEquals(MaxOperandLengthAndValue(16, 0UL), r(ViewMode.Standard, CategoryGroupType.None, NumberBase.Unknown, BitLength.Unknown))
        assertEquals(MaxOperandLengthAndValue(32, 0UL), r(ViewMode.Scientific, CategoryGroupType.None, NumberBase.Unknown, BitLength.Unknown))
        assertEquals(MaxOperandLengthAndValue(16, 0UL), r(ViewMode.None, CategoryGroupType.Converter, NumberBase.Unknown, BitLength.Unknown))
        val q = ULong.MAX_VALUE; val d = UInt.MAX_VALUE.toULong(); val w = UShort.MAX_VALUE.toULong(); val b = UByte.MAX_VALUE.toULong()
        val lens = mapOf(
            NumberBase.Hex to listOf(16L, 8L, 4L, 2L), NumberBase.Dec to listOf(19L, 10L, 5L, 3L),
            NumberBase.Oct to listOf(22L, 11L, 6L, 3L), NumberBase.Bin to listOf(64L, 32L, 16L, 8L),
        )
        val sizes = listOf(BitLength.QWord, BitLength.DWord, BitLength.Word, BitLength.Byte)
        val maxes = listOf(q, d, w, b)
        for ((base, ls) in lens) for (i in 0..3) {
            val shift = if (base == NumberBase.Dec) 1 else 0
            assertEquals("$base ${sizes[i]}", MaxOperandLengthAndValue(ls[i], maxes[i] shr shift), r(ViewMode.Programmer, CategoryGroupType.None, base, sizes[i]))
        }
        assertEquals(MaxOperandLengthAndValue(0, 0UL), r(ViewMode.None, CategoryGroupType.None, NumberBase.Unknown, BitLength.Unknown))
    }

    @Test fun sanitizeOperand() {
        for (s in listOf("((1234", "1234))", "-1234", "+1234", "-(1234)", "+(1234)", "12-34", "((((1234))))", "1'2'3'4", "'''''1234''''", "1_2_3_4", "______1234___"))
            assertEquals(s, "1234", cp.sanitizeOperand(s))
    }

    @Test fun currencySymbolsAreRemoved() {
        for (c in listOf('\u00A5', '\u00A4', '\u20B5', '$', '\u20A1', '\u20A9', '\u20AA', '\u20A6', '\u20B9', '\u00A3', '\u20AC'))
            assertEquals("$c", "5", cp.removeUnwantedCharsFromString("${c}5", en))
    }

    @Test fun tryOperandToULL() {
        val max = ULong.MAX_VALUE
        fun t(s: String, b: NumberBase) = cp.tryOperandToULL(s, b)
        assertEquals(0x1234UL, t("1234", NumberBase.Hex)); assertEquals(0xFFUL, t("FF", NumberBase.Hex))
        for (s in listOf("FFFFFFFFFFFFFFFF", "0xFFFFFFFFFFFFFFFF", "0XFFFFFFFFFFFFFFFF", "0X0FFFFFFFFFFFFFFFF")) assertEquals(s, max, t(s, NumberBase.Hex))
        assertEquals(1234UL, t("1234", NumberBase.Dec))
        for (s in listOf("18446744073709551615", "018446744073709551615")) assertEquals(s, max, t(s, NumberBase.Dec))
        assertEquals(511UL, t("777", NumberBase.Oct)); assertEquals(511UL, t("0777", NumberBase.Oct))
        for (s in listOf("1777777777777777777777", "01777777777777777777777")) assertEquals(s, max, t(s, NumberBase.Oct))
        assertEquals(15UL, t("1111", NumberBase.Bin)); assertEquals(2UL, t("0010", NumberBase.Bin))
        for (s in listOf("1".repeat(64), "0" + "1".repeat(64))) assertEquals(s, max, t(s, NumberBase.Bin))
        assertNull(t("0xFFFFFFFFFFFFFFFFF1", NumberBase.Hex))
        assertNull(t("18446744073709551616", NumberBase.Dec))
        assertNull(t("2000000000000000000000", NumberBase.Oct))
        assertNull(t("1".repeat(65), NumberBase.Bin))
        assertNull(t("-1", NumberBase.Dec)); assertNull(t("5555", NumberBase.Bin)); assertNull(t("xyz", NumberBase.Bin))
    }

    @Test fun standardScientificOperandLength() {
        for ((s, n) in listOf("" to 0L, "0.2" to 1L, "1.2" to 2L, "0." to 0L, "12345" to 5L, "-12345" to 6L)) assertEquals(s, n, cp.standardScientificOperandLength(s))
    }

    @Test fun programmerOperandLength() {
        fun l(s: String, b: NumberBase) = cp.programmerOperandLength(s, b)
        for (s in listOf("1001", "1001b", "1001B", "0b1001", "0B1001", "0y1001", "0Y1001")) assertEquals(s, 4L, l(s, NumberBase.Bin))
        assertEquals(1L, l("0b", NumberBase.Bin))
        for (s in listOf("123456", "0t123456", "0T123456", "0o123456", "0O123456")) assertEquals(s, 6L, l(s, NumberBase.Oct))
        assertEquals(0L, l("", NumberBase.Dec)); assertEquals(0L, l("-", NumberBase.Dec))
        for (s in listOf("12345", "-12345", "0n12345", "0N12345")) assertEquals(s, 5L, l(s, NumberBase.Dec))
        for (s in listOf("123ABC", "0x123ABC", "0X123ABC", "123ABCh", "123ABCH")) assertEquals(s, 6L, l(s, NumberBase.Hex))
    }
}
