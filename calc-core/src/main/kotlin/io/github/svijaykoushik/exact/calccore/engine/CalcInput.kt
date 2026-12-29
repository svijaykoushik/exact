// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CEngine/CalcInput.cpp, src/CalcManager/Header Files/CalcInput.h

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.RatContext
import io.github.svijaykoushik.exact.calccore.ratpack.RatText

internal const val MAX_STRLEN: Int = 84

private const val C_NUM_MAX_DIGITS = MAX_STRLEN
private const val C_EXP_MAX_DIGITS = 4

/** `CalcNumSec`: the digits of the base or of the exponent being entered, and its sign. */
internal class CalcNumSec {
    var value: StringBuilder = StringBuilder()
    var isNegative: Boolean = false

    fun clear() {
        value.setLength(0)
        isNegative = false
    }

    fun isEmpty(): Boolean = value.isEmpty()
}

/** `CalcInput`: the number being typed, as text. */
internal class CalcInput(private var decSymbol: Char = '.') {
    private var hasExponent = false
    private var hasDecimal = false
    private var decPtIndex = 0
    private val base = CalcNumSec()
    private val exponent = CalcNumSec()

    fun clear() {
        base.clear()
        exponent.clear()
        hasExponent = false
        hasDecimal = false
        decPtIndex = 0
    }

    fun tryToggleSign(isIntegerMode: Boolean, maxNumStr: String): Boolean {
        if (base.isEmpty()) {
            base.isNegative = false
            exponent.isNegative = false
        } else if (hasExponent) {
            exponent.isNegative = !exponent.isNegative
        } else {
            // When in integer only mode, it isn't always allowed to toggle, as toggling can cause the num to be out of bounds.
            if (isIntegerMode && base.isNegative) {
                if (base.value.length >= maxNumStr.length && base.value.last() > maxNumStr.last()) return false
            }
            base.isNegative = !base.isNegative
        }
        return true
    }

    fun tryAddDigit(value: Int, radix: Int, isIntegerMode: Boolean, maxNumStr: String, wordBitWidth: Int, maxDigits: Int): Boolean {
        // Convert from an integer into a character; this includes both hex and decimal digits.
        val chDigit: Char = if (value < 10) '0' + value else 'A' + (value - 10)
        val numSec: CalcNumSec
        var maxCount: Int
        if (hasExponent) {
            numSec = exponent
            maxCount = C_EXP_MAX_DIGITS
        } else {
            numSec = base
            maxCount = maxDigits
            if (hasDecimalPt()) maxCount++ // for the decimal point if it exists
            if (!numSec.isEmpty() && numSec.value[0] == '0') maxCount++ // for the leading zero
        }
        // Ignore leading zeros
        if (numSec.isEmpty() && value == 0) return true
        if (numSec.value.length < maxCount) {
            numSec.value.append(chDigit)
            return true
        }
        // If we don't have a digit limit, we can still add one more digit in integer mode, subject to the maximum value.
        if (isIntegerMode && numSec.value.length == maxCount && !hasExponent) {
            var allowExtraDigit = false
            if (radix == 8) {
                when (wordBitWidth % 3) {
                    1 -> allowExtraDigit = numSec.value[0] == '1'
                    2 -> allowExtraDigit = numSec.value[0] <= '3'
                }
            } else if (radix == 10) {
                if (numSec.value.length < maxNumStr.length) {
                    val cmpResult = numSec.value.toString().compareTo(maxNumStr.substring(0, numSec.value.length))
                    if (cmpResult < 0) {
                        allowExtraDigit = true
                    } else if (cmpResult == 0) {
                        val lastChar = maxNumStr[numSec.value.length]
                        if (chDigit <= lastChar) {
                            allowExtraDigit = true
                        } else if (numSec.isNegative && chDigit <= lastChar + 1) {
                            allowExtraDigit = true
                        }
                    }
                }
            }
            if (allowExtraDigit) {
                numSec.value.append(chDigit)
                return true
            }
        }
        return false
    }

    fun tryAddDecimalPt(): Boolean {
        // Already have a decimal pt or we're in the exponent
        if (hasDecimal || hasExponent) return false
        if (base.isEmpty()) base.value.append('0') // add a leading zero
        decPtIndex = base.value.length
        base.value.append(decSymbol)
        hasDecimal = true
        return true
    }

    fun hasDecimalPt(): Boolean = hasDecimal

    fun tryBeginExponent(): Boolean {
        // For compatibility, add a trailing dec point to the base number if it doesn't have one
        tryAddDecimalPt()
        if (hasExponent) return false // Already entering exponent
        hasExponent = true // Entering exponent
        return true
    }

    fun backspace() {
        if (hasExponent) {
            if (!exponent.isEmpty()) {
                exponent.value.setLength(exponent.value.length - 1)
                if (exponent.isEmpty()) exponent.clear()
            } else {
                hasExponent = false
            }
        } else {
            if (!base.isEmpty()) {
                base.value.setLength(base.value.length - 1)
                if (base.value.toString() == "0") base.value.setLength(base.value.length - 1)
            }
            if (base.value.length <= decPtIndex) {
                // No longer have a decimal point
                hasDecimal = false
                decPtIndex = 0
            }
            if (base.isEmpty()) base.clear()
        }
    }

    fun setDecimalSymbol(symbol: Char) {
        if (decSymbol != symbol) {
            decSymbol = symbol
            if (hasDecimal) base.value.setCharAt(decPtIndex, decSymbol) // Change the decimal point to the new symbol
        }
    }

    fun isEmpty(): Boolean = base.isEmpty() && !hasExponent && exponent.isEmpty() && !hasDecimal

    /** Empty string when the number is too long, as upstream returns. */
    fun toString(radix: Int): String {
        // In theory both the base and exponent could be C_NUM_MAX_DIGITS long.
        if (base.value.length > MAX_STRLEN || (hasExponent && exponent.value.length > MAX_STRLEN)) return ""
        val result = StringBuilder()
        if (base.isNegative) result.append('-')
        if (base.isEmpty()) result.append('0') else result.append(base.value)
        if (hasExponent) {
            // Add a decimal point if it is not already there
            if (!hasDecimal) result.append(decSymbol)
            result.append(if (radix == 10) 'e' else '^')
            result.append(if (exponent.isNegative) '-' else '+')
            if (exponent.isEmpty()) result.append('0') else result.append(exponent.value)
        }
        // Base and Exp can each be up to C_NUM_MAX_DIGITS in length, plus 4 characters for sign, dec, exp, and expSign.
        if (result.length > C_NUM_MAX_DIGITS * 2 + 4) return ""
        return result.toString()
    }

    fun toRational(ctx: RatContext, radix: Int, precision: Int): Rational {
        val rat = RatText.stringToRat(ctx, base.isNegative, base.value.toString(), exponent.isNegative, exponent.value.toString(), radix.toLong(), precision)
            ?: return Rational.of(0)
        return Rational(rat)
    }
}
