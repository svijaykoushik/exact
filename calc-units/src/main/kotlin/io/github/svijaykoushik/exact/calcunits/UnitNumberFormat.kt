// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/NumberFormattingUtils.cpp
package io.github.svijaykoushik.exact.calcunits

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max

/**
 * The number text rules of upstream's unit converter. Numbers are printed as the C++ runtime prints a double with
 * `fixed` or `scientific`: from the exact binary value, rounded half to even.
 */
internal object UnitNumberFormat {
    /** Removes trailing zeros after a decimal point, and the point itself when nothing follows it. */
    fun trimTrailingZeros(number: String): String {
        if ('.' !in number) return number
        var end = number.length
        while (end > 0 && number[end - 1] == '0') end--
        var result = number.substring(0, end)
        if (result.endsWith('.')) result = result.dropLast(1)
        return result
    }

    /** Digits of the text without a decimal point or minus sign, trailing zeros after the point not counted. */
    fun getNumberDigits(value: String): Int {
        val trimmed = trimTrailingZeros(value)
        var digits = trimmed.length
        if ('.' in trimmed) digits--
        if ('-' in trimmed) digits--
        return digits
    }

    /** Digits of the whole-number part (1 for zero); the fractional part of the logarithm is cut off. */
    fun getNumberDigitsWholeNumberPart(value: Double): Int =
        if (value == 0.0) 1 else (1 + max(0.0, log10(abs(value)))).toInt()

    /** `fixed << setprecision(numSignificant)`: that many decimals, no decimal point when it is 0. */
    fun roundSignificantDigits(num: Double, numSignificant: Int): String {
        val sign = if (isNegative(num)) "-" else ""
        val text = BigDecimal(abs(num)).setScale(numSignificant, RoundingMode.HALF_EVEN).toPlainString()
        return sign + text
    }

    /** `scientific << number` with the default precision of 6: `d.dddddde+XX`, at least two exponent digits. */
    fun toScientificNumber(number: Double): String {
        val sign = if (isNegative(number)) "-" else ""
        if (number == 0.0) return sign + "0.000000e+00"
        val rounded = BigDecimal(abs(number)).round(MathContext(7, RoundingMode.HALF_EVEN))
        val exponent = rounded.precision() - rounded.scale() - 1
        val digits = rounded.unscaledValue().toString().padEnd(7, '0')
        val expSign = if (exponent < 0) "-" else "+"
        return sign + digits[0] + "." + digits.substring(1, 7) + "e" + expSign + abs(exponent).toString().padStart(2, '0')
    }

    private fun isNegative(x: Double): Boolean = java.lang.Double.doubleToRawLongBits(x) < 0
}
