package io.github.svijaykoushik.exact.calcunits

import org.junit.Assert.assertEquals
import org.junit.Test

/** The text rules of upstream's NumberFormattingUtils, as the C++ runtime prints them (exact value, half to even). */
class UnitNumberFormatTest {
    @Test
    fun trimTrailingZerosKeepsIntegersAndDropsThePoint() {
        assertEquals("1.5", UnitNumberFormat.trimTrailingZeros("1.500"))
        assertEquals("1", UnitNumberFormat.trimTrailingZeros("1.000"))
        assertEquals("100", UnitNumberFormat.trimTrailingZeros("100"))
        assertEquals("0", UnitNumberFormat.trimTrailingZeros("0."))
        assertEquals("-0", UnitNumberFormat.trimTrailingZeros("-0.000"))
    }

    @Test
    fun numberDigitsIgnorePointSignAndTrailingZeros() {
        assertEquals(2, UnitNumberFormat.getNumberDigits("1.50")) // trimmed to 1.5
        assertEquals(2, UnitNumberFormat.getNumberDigits("-1.5"))
        assertEquals(3, UnitNumberFormat.getNumberDigits("100"))
        assertEquals(1, UnitNumberFormat.getNumberDigits("0"))
        assertEquals(15, UnitNumberFormat.getNumberDigits("123456789012345"))
    }

    @Test
    fun wholeNumberDigits() {
        assertEquals(1, UnitNumberFormat.getNumberDigitsWholeNumberPart(0.0))
        assertEquals(1, UnitNumberFormat.getNumberDigitsWholeNumberPart(0.5))
        assertEquals(1, UnitNumberFormat.getNumberDigitsWholeNumberPart(9.99))
        assertEquals(2, UnitNumberFormat.getNumberDigitsWholeNumberPart(10.0))
        assertEquals(16, UnitNumberFormat.getNumberDigitsWholeNumberPart(1e15))
        assertEquals(3, UnitNumberFormat.getNumberDigitsWholeNumberPart(-123.4))
    }

    @Test
    fun fixedRoundsTheExactBinaryValueHalfToEven() {
        assertEquals("0.12", UnitNumberFormat.roundSignificantDigits(0.125, 2)) // exact tie, even digit stays
        assertEquals("0.38", UnitNumberFormat.roundSignificantDigits(0.375, 2)) // exact tie, rounds up to even
        assertEquals("2", UnitNumberFormat.roundSignificantDigits(2.5, 0))
        assertEquals("4", UnitNumberFormat.roundSignificantDigits(3.5, 0))
        assertEquals("0.1", UnitNumberFormat.roundSignificantDigits(0.15, 1)) // 0.15 is a hair below the tie
        assertEquals("0.2", UnitNumberFormat.roundSignificantDigits(0.25, 1))
        assertEquals("2.54", UnitNumberFormat.roundSignificantDigits(2.54, 2))
        assertEquals("0.000000000000000", UnitNumberFormat.roundSignificantDigits(0.0, 15))
    }

    @Test
    fun fixedKeepsTheSignOfNegativeZeroAndOfValuesRoundedToZero() {
        assertEquals("-0", UnitNumberFormat.roundSignificantDigits(-0.0, 0))
        assertEquals("-0.00", UnitNumberFormat.roundSignificantDigits(-0.001, 2))
        assertEquals("-12.50", UnitNumberFormat.roundSignificantDigits(-12.5, 2))
    }

    @Test
    fun scientificHasSixDecimalsAndATwoDigitExponent() {
        assertEquals("1.000000e+18", UnitNumberFormat.toScientificNumber(1e18))
        assertEquals("1.500000e-15", UnitNumberFormat.toScientificNumber(1.5e-15))
        assertEquals("-2.500000e+20", UnitNumberFormat.toScientificNumber(-2.5e20))
        assertEquals("1.234568e+16", UnitNumberFormat.toScientificNumber(12345678901234567.0))
        assertEquals("1.000000e+06", UnitNumberFormat.toScientificNumber(999999.99999999))
        assertEquals("1.000000e+100", UnitNumberFormat.toScientificNumber(1e100))
        // Exact ties at the seventh decimal go to the even digit, as the C++ runtime prints them.
        assertEquals("1.234566e+17", UnitNumberFormat.toScientificNumber(12345665e10))
        assertEquals("1.234568e+17", UnitNumberFormat.toScientificNumber(12345675e10))
        assertEquals("1.000000e-100", UnitNumberFormat.toScientificNumber(1e-100))
    }
}
