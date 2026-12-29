// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalculatorUnitTests/CalcEngineTests.cpp

package io.github.svijaykoushik.exact.calccore.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The expectations of upstream `CalcEngineTests`; each test has the name of the upstream `TEST_METHOD`. */
class CalcEngineTest {
    private val shared = EngineShared()
    private val display = RecordingCalcDisplay()
    private val historyItems = mutableListOf<String>()
    private val engine = CalcEngine(
        false, // Respect Order of Operations
        false, // Set to Integer Mode
        shared,
        display,
        object : HistoryDisplay {
            override fun addToHistory(tokens: List<Pair<String, Int>>, commands: List<ExpressionCommand>, result: String): Int {
                historyItems.add(result)
                return historyItems.size - 1
            }
        },
    )

    private fun group(s: String, radix: Int) = engine.groupDigitsPerRadix(s, radix)
    private fun invalid(s: String, exp: Int, mantissa: Int, radix: Int) = engine.isNumberInvalid(s, exp, mantissa, radix)

    @Test
    fun testGroupDigitsPerRadix() {
        // Empty/Error cases
        assertTrue(group("", 10).isEmpty())
        assertEquals("grouping on invalid base returns original string", "12345678", group("12345678", 9))
        // Octal
        assertEquals("1 234 567", group("1234567", 8))
        assertEquals("123", group("123", 8))
        // Binary/Hexadecimal
        assertEquals("12 3456 7890", group("1234567890", 2))
        assertEquals("1234", group("1234", 2))
        assertEquals("12 3456 7890", group("1234567890", 16))
        assertEquals("1234", group("1234", 16))
        // Decimal
        assertEquals("1,234,567,890", group("1234567890", 10))
        assertEquals("1,234,567.89", group("1234567.89", 10))
        assertEquals("1,234,567e89", group("1234567e89", 10))
        assertEquals("1,234,567.89e5", group("1234567.89e5", 10))
        assertEquals("-123,456,789", group("-123456789", 10))
    }

    @Test
    fun testIsNumberInvalid() {
        // Binary Number Checks
        for (s in listOf("0", "1", "0011", "1100")) assertEquals(0, invalid(s, 0, 0, 2))
        for (s in listOf("2", "A", "0.1")) assertEquals(IDS_ERR_UNK_CH, invalid(s, 0, 0, 2))
        // Octal Number Checks
        for (s in listOf("0", "7", "01234567", "76543210")) assertEquals(0, invalid(s, 0, 0, 8))
        for (s in listOf("8", "A", "0.7")) assertEquals(IDS_ERR_UNK_CH, invalid(s, 0, 0, 8))
        // Hexadecimal Number Checks
        for (s in listOf("0", "F", "0123456789ABCDEF", "FEDCBA9876543210")) assertEquals(0, invalid(s, 0, 0, 16))
        for (s in listOf("G", "abcdef", "x", "0.1")) assertEquals(IDS_ERR_UNK_CH, invalid(s, 0, 0, 16))

        // Decimal Number Checks. Special case errors: long exponent, long mantissa
        val longExp = "1e12345"
        assertEquals(0, invalid(longExp, 5, 100, 10))
        assertEquals(IDS_ERR_INPUT_OVERFLOW, invalid(longExp, 4, 100, 10))

        // Mantissa length is the sum of the digits before the decimal separator minus leading zeroes, and the digits
        // after it including trailing zeroes. Each of these calculates as a length of 5.
        val longMantStrs = listOf("10000", "10.000", "0000012345", "123.45", "0.00123", "0.12345", "-123.45e678")
        for (s in longMantStrs) assertEquals(0, invalid(s, 100, 5, 10))
        for (s in longMantStrs) assertEquals(IDS_ERR_INPUT_OVERFLOW, invalid(s, 100, 4, 10))

        // Regex matching (descriptions taken from CalcUtils.cpp)
        val validDecStrs = listOf(
            "+1", "-1", "1", // an optional + or -
            "-", "", "1234567890", // followed by zero or more digits
            "1.0", "-.", "1.", // followed by an optional decimal point
            "0.0", "0.123456", // followed by zero or more digits
            "1e", "1.e", "-e", // followed by an optional exponent ('e')
            "1e+12345", "1e-12345", "1e123", // an exponent is optionally followed by + or - and zero or more digits
            "-123.456e+789", // all together
        )
        for (s in validDecStrs) assertEquals("'$s'", 0, invalid(s, 100, 100, 10))
        for (s in listOf("x123", "123-", "1e1.2", "1-e2")) assertEquals("'$s'", IDS_ERR_UNK_CH, invalid(s, 100, 100, 10))
    }

    @Test
    fun testDigitGroupingStringToGroupingVector() {
        assertEquals(emptyList<Int>(), digitGroupingStringToGroupingVector(""))
        assertEquals(listOf(1), digitGroupingStringToGroupingVector("1"))
        assertEquals(listOf(3, 0), digitGroupingStringToGroupingVector("3;0"))
        assertEquals(listOf(3, 0, 0), digitGroupingStringToGroupingVector("3;0;0"))
        assertEquals(listOf(5, 3, 2, 4, 6), digitGroupingStringToGroupingVector("5;3;2;4;6"))
        assertEquals(listOf(15, 15, 15, 0), digitGroupingStringToGroupingVector("15;15;15;0"))
        assertEquals("oversize grouping is ignored", listOf(4, 7, 0), digitGroupingStringToGroupingVector("4;16;7;25;0"))
        assertEquals("does not go past the end of the range", listOf(3, 0), digitGroupingStringToGroupingVector("3;0;0".substring(0, 3)))
    }

    @Test
    fun testGroupDigits() = with(engine) {
        var result = "1234567"
        assertEquals("empty delimiter", result, groupDigits("", listOf(3, 0), "1234567", false))
        assertEquals("empty grouping", result, groupDigits(",", emptyList(), "1234567", false))
        assertEquals("1,234,567", groupDigits(",", listOf(3, 0), "1234567", false))
        assertEquals("1 234 567", groupDigits(" ", listOf(3, 0), "1234567", false))
        assertEquals("1|||234|||567", groupDigits("|||", listOf(3, 0), "1234567", false))
        assertEquals("12,345e67", groupDigits(",", listOf(3, 0), "12345e67", false))
        assertEquals("12,345.67", groupDigits(",", listOf(3, 0), "12345.67", false))
        assertEquals("1,234.56e7", groupDigits(",", listOf(3, 0), "1234.56e7", false))
        assertEquals("-1,234,567", groupDigits(",", listOf(3, 0), "-1234567", true))

        // Test various groupings
        result = "1234567890123456"
        assertEquals("no grouping", result, groupDigits(",", listOf(0, 0), "1234567890123456", false))
        result = "1234567890123,456"
        assertEquals("non-repeating grouping", result, groupDigits(",", listOf(3), "1234567890123456", false))
        assertEquals(result, groupDigits(",", listOf(3, 0, 0), "1234567890123456", false))
        result = "12,34,56,78,901,23456"
        assertEquals("multigroup with repeating grouping", result, groupDigits(",", listOf(5, 3, 2, 0), "1234567890123456", false))
        result = "1234,5678,9012,3456"
        assertEquals("repeating non-standard grouping", result, groupDigits(",", listOf(4, 0), "1234567890123456", false))
        result = "123456,78,901,23456"
        assertEquals("multigroup non-repeating grouping", result, groupDigits(",", listOf(5, 3, 2), "1234567890123456", false))
        assertEquals(result, groupDigits(",", listOf(5, 3, 2, 0, 0), "1234567890123456", false))
    }

    @Test
    fun testInvalidPrecedenceStackResets() {
        val invalidCounts = listOf(Pair(0, MAXPRECDEPTH + 1), Pair(MAXPRECDEPTH + 1, MAXPRECDEPTH), Pair(1, 0))
        for ((openParens, precedenceOps) in invalidCounts) {
            engine.openParenCount = openParens
            engine.precedenceOpCount = precedenceOps
            engine.processCommand(Idc.IDC_0 + 5)
            assertEquals(0, engine.openParenCount)
            assertEquals(0, engine.precedenceOpCount)
            engine.processCommand(Idc.IDC_0 + 1)
            engine.processCommand(Idc.IDC_ADD)
            engine.processCommand(Idc.IDC_0 + 2)
            engine.processCommand(Idc.IDC_EQU)
            assertEquals("3", engine.getCurrentResultForRadix(10, 32, false))
        }
    }

    @Test
    fun testMissingParenthesisMarkerResets() {
        engine.openParenCount = 1
        engine.precedenceOpCount = 1
        engine.nPrecOp[0] = Idc.IDC_ADD
        engine.processCommand(Idc.IDC_CLOSEP)
        assertEquals(0, engine.openParenCount)
        assertEquals(0, engine.precedenceOpCount)
        engine.processCommand(Idc.IDC_0 + 3)
        engine.processCommand(Idc.IDC_EQU)
        assertEquals("3", engine.getCurrentResultForRadix(10, 32, false))
    }

    @Test
    fun testFullPrecedenceStackRejectsBinaryOperator() {
        engine.fPrecedence = true
        for (i in 0 until MAXPRECDEPTH) engine.processCommand(Idc.IDC_OPENP)
        engine.processCommand(Idc.IDC_0 + 1)
        engine.processCommand(Idc.IDC_ADD)
        engine.processCommand(Idc.IDC_0 + 2)
        engine.processCommand(Idc.IDC_MUL)
        engine.processCommand(Idc.IDC_EQU)
        assertEquals("3", engine.getCurrentResultForRadix(10, 32, false))
        assertEquals(0, engine.openParenCount)
        assertEquals(0, engine.precedenceOpCount)
    }

    @Test
    fun testParenthesisMarkerCapacity() {
        engine.fPrecedence = true
        engine.processCommand(Idc.IDC_0 + 1)
        engine.processCommand(Idc.IDC_ADD)
        engine.processCommand(Idc.IDC_0 + 2)
        engine.processCommand(Idc.IDC_MUL)
        for (i in 0 until MAXPRECDEPTH) engine.processCommand(Idc.IDC_OPENP)
        assertEquals(MAXPRECDEPTH - 1, engine.openParenCount)
        assertEquals(MAXPRECDEPTH, engine.precedenceOpCount)
        engine.processCommand(Idc.IDC_0 + 1)
        engine.processCommand(Idc.IDC_EQU)
        assertEquals("3", engine.getCurrentResultForRadix(10, 32, false))
        assertEquals(0, engine.openParenCount)
        assertEquals(0, engine.precedenceOpCount)
    }
}
