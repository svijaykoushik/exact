// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalculatorUnitTests/CalcInputTest.cpp

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.RatContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The expectations of upstream `CalcInputTest`; each test has the name of the upstream `TEST_METHOD`. */
class CalcInputTest {
    private lateinit var input: CalcInput

    @Before
    fun commonSetup() {
        input = CalcInput('.')
    }

    @After
    fun cleanup() {
        input.clear()
        input.setDecimalSymbol('.')
    }

    /** `TryAddDigit(value, 10, false, L"999", 64, 32)`, the call most tests use. */
    private fun add(value: Int) = input.tryAddDigit(value, 10, false, "999", 64, 32)

    private fun toggle(integerMode: Boolean = false, max: String = "999") = input.tryToggleSign(integerMode, max)

    @Test
    fun clear() {
        add(1)
        toggle()
        input.tryAddDecimalPt()
        add(2)
        input.tryBeginExponent()
        add(3)
        assertEquals("Verify input is correct.", "-1.2e+3", input.toString(10))
        input.clear()
        assertEquals("Verify input is 0 after clear.", "0", input.toString(10))
    }

    @Test
    fun tryToggleSignZero() {
        assertTrue(toggle())
        assertEquals("Verify toggling 0 does not create -0.", "0", input.toString(10))
    }

    @Test
    fun tryToggleSignExponent() {
        add(1)
        input.tryBeginExponent()
        add(2)
        assertTrue(toggle())
        assertEquals("1.e-2", input.toString(10))
        assertTrue(toggle())
        assertEquals("1.e+2", input.toString(10))
    }

    @Test
    fun tryToggleSignBase() {
        add(1)
        assertTrue(toggle())
        assertEquals("-1", input.toString(10))
        assertTrue(toggle())
        assertEquals("1", input.toString(10))
    }

    @Test
    fun tryToggleSignBaseIntegerMode() {
        add(1)
        assertTrue(toggle(true))
        assertEquals("-1", input.toString(10))
    }

    @Test
    fun tryToggleSignRollover() {
        add(1)
        add(2)
        assertTrue(toggle(true, "127"))
        add(8)
        assertFalse("toggling base sign in integer mode fails on rollover", toggle(true, "127"))
        assertEquals("-128", input.toString(10))
    }

    @Test
    fun tryAddDigitLeadingZeroes() {
        assertTrue(add(0))
        assertTrue(add(0))
        assertTrue(add(0))
        assertEquals("Verify leading zeros are ignored.", "0", input.toString(10))
    }

    @Test
    fun tryAddDigitMaxCount() {
        assertTrue(add(1))
        assertEquals("1", input.toString(10))
        assertFalse(input.tryAddDigit(2, 10, false, "999", 64, 1))
        assertEquals("1", input.toString(10))
        input.tryBeginExponent()
        assertTrue(add(1))
        assertTrue(add(2))
        assertTrue(add(3))
        assertTrue(add(4))
        assertFalse(add(5))
        assertEquals("1.e+1234", input.toString(10))
        input.clear()
        input.tryAddDecimalPt()
        assertTrue("decimal point and leading zero do not count toward maxDigits", input.tryAddDigit(1, 10, false, "999", 64, 1))
        assertEquals("0.1", input.toString(10))
    }

    @Test
    fun tryAddDigitValues() {
        // TryAddDigit does not validate whether the digit fits within the current radix.
        for (i in 0 until 25) {
            assertTrue("TryAddDigit succeeds for $i", add(i))
            input.clear()
        }
    }

    @Test
    fun tryAddDigitRolloverBaseCheck() {
        add(1)
        assertFalse(input.tryAddDigit(2, 16, true, "999", 64, 1))
        assertFalse(input.tryAddDigit(1, 2, true, "999", 64, 1))
    }

    @Test
    fun tryAddDigitRolloverOctalByte() {
        input.tryAddDigit(1, 8, true, "777", 64, 32)
        assertTrue(input.tryAddDigit(2, 8, true, "377", 8, 1))
        input.clear()
        input.tryAddDigit(4, 8, true, "777", 64, 32)
        assertFalse(input.tryAddDigit(2, 8, true, "377", 8, 1))
    }

    @Test
    fun tryAddDigitRolloverOctalWord() {
        input.tryAddDigit(1, 8, true, "777", 64, 32)
        assertTrue(input.tryAddDigit(2, 8, true, "377", 16, 1))
        input.clear()
        input.tryAddDigit(2, 8, true, "777", 64, 32)
        assertFalse(input.tryAddDigit(2, 8, true, "377", 16, 1))
    }

    @Test
    fun tryAddDigitRolloverOctalDword() {
        input.tryAddDigit(1, 8, true, "777", 64, 32)
        assertTrue(input.tryAddDigit(2, 8, true, "377", 32, 1))
        input.clear()
        input.tryAddDigit(4, 8, true, "777", 64, 32)
        assertFalse(input.tryAddDigit(2, 8, true, "377", 32, 1))
    }

    @Test
    fun tryAddDigitRolloverOctalQword() {
        input.tryAddDigit(1, 8, true, "777", 64, 32)
        assertTrue(input.tryAddDigit(2, 8, true, "377", 64, 1))
        input.clear()
        input.tryAddDigit(2, 8, true, "777", 64, 32)
        assertFalse(input.tryAddDigit(2, 8, true, "377", 64, 1))
    }

    @Test
    fun tryAddDigitRolloverDecimal() {
        input.tryAddDigit(1, 10, true, "127", 64, 32)
        assertFalse("cannot add a digit if input size matches maxStr size", input.tryAddDigit(0, 10, true, "1", 8, 1))
        input.tryAddDigit(2, 10, true, "127", 64, 32)
        assertFalse("cannot add a digit if n char comparison > 0", input.tryAddDigit(2, 10, true, "110", 8, 2))
        assertTrue("can add a digit if n char comparison < 0", input.tryAddDigit(7, 10, true, "130", 8, 2))
        input.clear()
        input.tryAddDigit(1, 10, true, "127", 64, 32)
        input.tryAddDigit(2, 10, true, "127", 64, 32)
        assertFalse("cannot add a digit if digit exceeds max value", input.tryAddDigit(8, 10, true, "127", 8, 2))
        assertTrue("can add a digit if digit does not exceed max value", input.tryAddDigit(7, 10, true, "127", 8, 2))
        input.backspace()
        input.tryToggleSign(true, "127")
        assertFalse("negative: cannot add a digit if digit exceeds max value", input.tryAddDigit(9, 10, true, "127", 8, 2))
        assertTrue("negative: can add a digit if digit does not exceed max value", input.tryAddDigit(8, 10, true, "127", 8, 2))
    }

    @Test
    fun tryAddDecimalPtEmpty() {
        assertFalse(input.hasDecimalPt())
        assertTrue(input.tryAddDecimalPt())
        assertTrue(input.hasDecimalPt())
        assertEquals("0.", input.toString(10))
    }

    @Test
    fun tryAddDecimalPointTwice() {
        assertFalse(input.hasDecimalPt())
        assertTrue(input.tryAddDecimalPt())
        assertTrue(input.hasDecimalPt())
        assertFalse(input.tryAddDecimalPt())
    }

    @Test
    fun tryAddDecimalPointExponent() {
        add(1)
        input.tryBeginExponent()
        add(2)
        assertFalse(input.tryAddDecimalPt())
    }

    @Test
    fun tryBeginExponentNoExponent() {
        add(1)
        assertTrue(input.tryBeginExponent())
        assertEquals("1.e+0", input.toString(10))
    }

    @Test
    fun tryBeginExponentWithExponent() {
        add(1)
        assertTrue(input.tryBeginExponent())
        assertFalse(input.tryBeginExponent())
    }

    @Test
    fun backspaceZero() {
        input.backspace()
        assertEquals("0", input.toString(10))
    }

    @Test
    fun backspaceSingleChar() {
        add(1)
        assertEquals("1", input.toString(10))
        input.backspace()
        assertEquals("0", input.toString(10))
    }

    @Test
    fun backspaceMultiChar() {
        add(1)
        add(2)
        assertEquals("12", input.toString(10))
        input.backspace()
        assertEquals("1", input.toString(10))
    }

    @Test
    fun backspaceDecimal() {
        add(1)
        input.tryAddDecimalPt()
        assertEquals("1.", input.toString(10))
        assertTrue(input.hasDecimalPt())
        input.backspace()
        assertEquals("1", input.toString(10))
        assertFalse(input.hasDecimalPt())
    }

    @Test
    fun backspaceMultiCharDecimal() {
        add(1)
        input.tryAddDecimalPt()
        add(2)
        add(3)
        assertEquals("1.23", input.toString(10))
        input.backspace()
        assertEquals("1.2", input.toString(10))
    }

    /** Issue #817: prefixed multiple zeros. */
    @Test
    fun backspaceZeroDecimalWithoutPrefixZeros() {
        add(0)
        input.tryAddDecimalPt()
        assertEquals("0.", input.toString(10))
        input.backspace()
        add(0)
        assertEquals("0", input.toString(10))
    }

    @Test
    fun setDecimalSymbol() {
        input.tryAddDecimalPt()
        assertEquals("0.", input.toString(10))
        input.setDecimalSymbol(',')
        assertEquals("0,", input.toString(10))
    }

    @Test
    fun toStringEmpty() = assertEquals("0", input.toString(10))

    @Test
    fun toStringNegative() {
        add(1)
        toggle()
        assertEquals("-1", input.toString(10))
    }

    @Test
    fun toStringExponentBase10() {
        add(1)
        input.tryBeginExponent()
        assertEquals("1.e+0", input.toString(10))
    }

    @Test
    fun toStringExponentBase8() {
        add(1)
        input.tryBeginExponent()
        assertEquals("1.^+0", input.toString(8))
    }

    @Test
    fun toStringExponentNegative() {
        input.tryAddDigit(1, 8, false, "999", 64, 32)
        input.tryBeginExponent()
        toggle()
        assertEquals("1.e-0", input.toString(10))
    }

    @Test
    fun toStringExponentPositive() {
        add(1)
        input.tryBeginExponent()
        add(2)
        add(3)
        add(4)
        assertEquals("1.e+234", input.toString(10))
    }

    @Test
    fun toStringInteger() {
        add(1)
        assertEquals("1", input.toString(10))
    }

    @Test
    fun toStringBaseTooLong() {
        val maxStr = StringBuilder()
        for (i in 0 until MAX_STRLEN + 1) {
            maxStr.append('1')
            input.tryAddDigit(1, 10, false, maxStr.toString(), 64, 100)
        }
        assertTrue("a base value that is too large yields an empty string", input.toString(10).isEmpty())
    }

    @Test
    fun toStringExponentTooLong() {
        add(1)
        input.tryBeginExponent()
        val maxStr = StringBuilder("11")
        var exponentCapped = false
        for (i in 0 until MAX_STRLEN + 1) {
            maxStr.append('1')
            if (!input.tryAddDigit(1, 10, false, maxStr.toString(), 64, MAX_STRLEN + 25)) exponentCapped = true
        }
        val result = input.toString(10)
        // TryAddDigit caps the exponent length to C_EXP_MAX_DIGITS = 4, so ToString() succeeds.
        if (exponentCapped) assertEquals("1.e+1111", result) else assertTrue(result.isEmpty())
    }

    @Test
    fun toRational() {
        add(1)
        add(2)
        add(3)
        assertEquals("123", input.toString(10))
        val ctx = RatContext().also { it.configure(10, 32) }
        val rat = input.toRational(ctx, 10, 0) // upstream passes `false` as the precision
        assertEquals(1, rat.p.cdigit)
        assertEquals(123L, rat.p.limb(0))
    }
}
