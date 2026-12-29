// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CEngine/scidisp.cpp

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.CalcError
import io.github.svijaykoushik.exact.calccore.ratpack.CalcException
import io.github.svijaykoushik.exact.calccore.ratpack.NumberFormat

private const val MAX_EXPONENT = 4
private const val MAX_GROUPING_SIZE = 16L

/** Truncates if too big, makes it non negative. Doesn't do anything if not in integer mode. */
internal fun CalcEngine.truncateNumForIntMath(rat: Rational): Rational {
    if (!fIntegerMode) return rat
    with(math) {
        // Truncate to an integer. Do not round here.
        var result = integer(rat)
        // Can be converting a dec negative number to Hex/Oct/Bin rep. Use 2's complement form. Check the range.
        if (lt(result, Rational.of(0))) {
            // if negative make positive by doing a twos complement
            result = -result - Rational.of(1)
            result = result xor getChopNumber()
        }
        result = result and getChopNumber()
        return result
    }
}

/**
 * `DisplayNum`: converts currentVal to a string in the current radix. Only changes the display if we are in record
 * mode, this is the first time it was called, or something important has changed since the last time.
 */
internal fun CalcEngine.displayNum() {
    val previous = shared.lastDisplay
    val changed = bRecord || with(math) { ne(previous.value, currentVal) } || previous.precision != precision ||
        previous.radix != radix || previous.nFE != nFE.ordinal || !previous.useSep || previous.numWidth != numWidth ||
        previous.intMath != fIntegerMode || previous.record != bRecord
    if (changed) {
        previous.precision = precision
        previous.radix = radix
        previous.nFE = nFE.ordinal
        previous.numWidth = numWidth
        previous.intMath = fIntegerMode
        previous.record = bRecord
        previous.useSep = true

        if (bRecord) {
            // Display the string and return.
            numberString = input.toString(radix)
        } else {
            // If we're in Programmer mode, perform integer truncation so e.g. 5 / 2 * 2 results in 4, not 5.
            if (fIntegerMode) currentVal = truncateNumForIntMath(currentVal)
            numberString = getStringForDisplay(currentVal, radix)
        }

        // Displayed number can go through transformation. So copy it after transformation
        previous.value = currentVal

        if (radix == 10 && isNumberInvalid(numberString, MAX_EXPONENT, precision, radix) != 0) {
            displayError(CalcError.OVERFLOW)
        } else {
            // Display the string and return.
            setPrimaryDisplay(groupDigitsPerRadix(numberString, radix))
        }
    }
}

/** Nonzero (an error string id) if the number string is not valid for the radix. */
internal fun CalcEngine.isNumberInvalid(numberString: String, maxExp: Int, maxMantissa: Int, radix: Int): Int {
    var error = 0
    if (radix == 10) {
        // an optional + or -, zero or more digits, an optional decimal point, zero or more digits, an optional
        // exponent: e, optionally followed by a + or -, which is followed by zero or more digits
        val rx = Regex("[+-]?(\\d*)[\\Q$decimalSeparator\\E]?(\\d*)(?:e[+-]?(\\d*))?")
        val m = rx.matchEntire(numberString)
        if (m != null) {
            // Check that exponent isn't too long
            val expLength = m.groups[3]?.value?.length ?: 0
            if (expLength > maxExp) {
                error = IDS_ERR_INPUT_OVERFLOW
            } else {
                val integerPart = m.groups[1]?.value ?: ""
                var i = 0
                while (i != integerPart.length && integerPart[i] == '0') i++
                val mantissa = (integerPart.length - i) + (m.groups[2]?.value?.length ?: 0)
                if (mantissa > maxMantissa) error = IDS_ERR_INPUT_OVERFLOW
            }
        } else {
            error = IDS_ERR_UNK_CH
        }
    } else {
        for (c in numberString) {
            if (radix == 16) {
                if (!(c in '0'..'9' || (c in 'A'..'F'))) error = IDS_ERR_UNK_CH
            } else if (c < '0' || c.code >= '0'.code + radix) {
                error = IDS_ERR_UNK_CH
            }
        }
    }
    return error
}

private const val CSTRINGSENGMAX = 99 + 10 + 1 // IDS_ERRORS_FIRST + IDS_INSUFFICIENT_DATA + 1
internal const val IDS_ERR_UNK_CH = CSTRINGSENGMAX + 1
internal const val IDS_ERR_INPUT_OVERFLOW = CSTRINGSENGMAX + 9

/**
 * `DigitGroupingStringToGroupingVector`: "3;0" is a group of 3 repeating, "3;2;0" 3 then 2s, "5;3;2" 5, 3 and 2 once,
 * "0;0" none. Parses each number as `wcstoul` does.
 */
internal fun digitGroupingStringToGroupingVector(groupingString: String): List<Int> {
    val grouping = mutableListOf<Int>()
    var itr = 0
    val end = groupingString.length
    while (itr != end) {
        // Try to parse a grouping number from the string
        val (value, next) = wcstoul(groupingString, itr)
        // If we successfully parsed a group, add it to the grouping.
        if (java.lang.Long.compareUnsigned(value, MAX_GROUPING_SIZE) < 0) grouping.add(value.toInt())
        // If we found a grouping and aren't at the end of the string yet, jump to the next position in the string (the ';').
        // The loop will then increment us to the next character, which should be a number.
        if (next < groupingString.length) itr = next
        itr++
    }
    return grouping
}

/** `wcstoul(s + start, &next, 10)`: the value (unsigned) and the index after the parsed text (start if none). */
private fun wcstoul(s: String, start: Int): Pair<Long, Int> {
    var i = start
    while (i < s.length && (s[i] == ' ' || s[i] in '\t'..'\r')) i++
    var negative = false
    if (i < s.length && (s[i] == '+' || s[i] == '-')) {
        negative = s[i] == '-'
        i++
    }
    val digitsStart = i
    var value = java.math.BigInteger.ZERO
    while (i < s.length && s[i] in '0'..'9') {
        value = value.multiply(java.math.BigInteger.TEN).add(java.math.BigInteger.valueOf((s[i] - '0').toLong()))
        i++
    }
    if (i == digitsStart) return Pair(0L, start)
    val max = java.math.BigInteger.ONE.shiftLeft(64).subtract(java.math.BigInteger.ONE)
    var result = if (value > max) max else value // overflow gives ULONG_MAX
    if (negative) result = java.math.BigInteger.ONE.shiftLeft(64).subtract(result).and(max)
    return Pair(result.toLong(), i)
}

internal fun CalcEngine.groupDigitsPerRadix(numberString: String, radix: Int): String {
    if (numberString.isEmpty()) return ""
    return when (radix) {
        10 -> groupDigits(groupSeparator.toString(), decGrouping, numberString, numberString[0] == '-')
        8 -> groupDigits(" ", listOf(3, 0), numberString)
        2, 16 -> groupDigits(" ", listOf(4, 0), numberString)
        else -> numberString
    }
}

/**
 * `GroupDigits`: adds the separator to the display string according to the grouping vector: "0,0" no grouping, "3,0"
 * every 3 digits, "3" the first 3 then none, "3,2,0" the first 3 and then every 2, "5,3,2,0" 5, 3, then every 2.
 */
internal fun CalcEngine.groupDigits(delimiter: String, grouping: List<Int>, displayString: String, isNumNegative: Boolean = false): String {
    // if there's nothing to do, bail
    if (delimiter.isEmpty() || grouping.isEmpty()) return displayString

    val n = displayString.length
    // Find the position of exponential 'e' in the string
    val exp = displayString.indexOf('e')
    val hasExponent = exp != -1
    // Find the position of decimal point in the string
    val dec = displayString.indexOf(decimalSeparator)
    val hasDecimal = dec != -1

    // `r` counts characters from the end: the reverse iterator, where r == n is rend().
    // It starts at the end of the portion of the number subject to grouping (i.e. left of the decimal).
    var r = when {
        hasDecimal -> n - dec
        hasExponent -> n - exp
        else -> 0
    }

    val result = StringBuilder()
    var groupingSize = 0
    var groupIdx = 0
    var currGrouping = grouping[groupIdx]

    // Mark the 'end' of the string as either rend() or rend()-1 if there is a negative sign.
    // We exclude the sign here because we don't want to end up with e.g. "-,123,456"
    val reverseEnd = n - (if (isNumNegative) 1 else 0)
    while (r != reverseEnd) {
        result.append(displayString[n - 1 - r])
        r++
        groupingSize++
        // If a group is complete, add a separator. Do not add a separator if the grouping size is 0 or we are at the
        // end of the digit string.
        if (currGrouping != 0 && (groupingSize % currGrouping) == 0 && r != reverseEnd) {
            result.append(delimiter)
            groupingSize = 0 // reset for a new group

            // Shift the grouping to next values if they exist
            if (groupIdx != grouping.size) {
                ++groupIdx
                // Loop through grouping vector until we find a non-zero value. "0" values may appear as "3;0" or "3;0;0".
                // A 0 in the last position means repeat the previous grouping. A 0 in another position is a group.
                currGrouping = 0
                while (groupIdx != grouping.size) {
                    // If it's a non-zero value, that's our new group
                    if (grouping[groupIdx] != 0) {
                        currGrouping = grouping[groupIdx]
                        break
                    }
                    // Otherwise, save the previous grouping in case we need to repeat it
                    currGrouping = grouping[groupIdx - 1]
                    ++groupIdx
                }
            }
        }
    }

    // now copy the negative sign if it is there
    if (isNumNegative) result.append(displayString[0])
    result.reverse()

    // Add the right (fractional or exponential) part of the number to the final string.
    if (hasDecimal) {
        result.append(displayString, dec, n)
    } else if (hasExponent) {
        result.append(displayString, exp, n)
    }
    return result.toString()
}

internal fun CalcEngine.setPrimaryDisplay(text: String, isError: Boolean = false) {
    calcDisplay?.let {
        it.setPrimaryDisplay(text, isError)
        it.setIsInError(isError)
    }
}

internal fun CalcEngine.getStringForDisplay(rat: Rational, radix: Int): String {
    var result = ""
    // Check for standard\scientific mode
    if (!fIntegerMode) {
        result = math.toString(rat, radix, nFE, precision)
    } else {
        // Programmer mode: find most significant bit to determine if number is negative
        var tempRat = truncateNumForIntMath(rat)
        try {
            with(math) {
                val w64Bits = toUInt64(tempRat)
                val msb = ((w64Bits ushr (dwWordBitWidth - 1)) and 1L) != 0L
                if (radix == 10 && msb) {
                    // If high bit is set, then get the decimal number in negative 2's complement form.
                    tempRat = -((tempRat xor getChopNumber()) + Rational.of(1))
                }
                result = toString(tempRat, radix, nFE, precision)
            }
        } catch (_: CalcException) {
        }
    }
    return result
}

internal fun CalcEngine.getCurrentResultForRadix(radix: Int, precision: Int, groupDigitsPerRadix: Boolean): String {
    val rat = if (bRecord) input.toRational(shared.ctx, this.radix, this.precision) else currentVal
    shared.ctx.configure(this.radix, precision)
    val numberString = getStringForDisplay(rat, radix)
    if (numberString.isNotEmpty()) {
        // Revert the precision to previously stored precision
        shared.ctx.configure(this.radix, this.precision)
    }
    return if (groupDigitsPerRadix) groupDigitsPerRadix(numberString, radix) else numberString
}
