// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/conv.cpp

package io.github.svijaykoushik.exact.calccore.ratpack

/** `NumberFormat` of ratpak.h. */
internal enum class NumberFormat { Float, Scientific, Engineering }

/**
 * Conversion between strings and Ratpack numbers.
 *
 * Strings are handled as UTF-16 code units, as the Windows `wchar_t` of the Microsoft source does.
 */
internal object RatText {
    private const val DIGITS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz_@"
    private const val MAX_ZEROS_AFTER_DECIMAL = 2

    // input classes
    private const val DP = 0
    private const val ZR = 1
    private const val NZ = 2
    private const val SG = 3
    private const val EX = 4

    // states
    private const val START = 0
    private const val MANTS = 1
    private const val LZ = 2
    private const val LZDP = 3
    private const val LD = 4
    private const val DZ = 5
    private const val DD = 6
    private const val DDP = 7
    private const val EXPB = 8
    private const val EXPS = 9
    private const val EXPD = 10
    private const val EXPBZ = 11
    private const val EXPSZ = 12
    private const val EXPDZ = 13
    private const val ERR = 14

    private val machine = arrayOf(
        intArrayOf(LZDP, LZ, LD, MANTS, ERR), // START
        intArrayOf(LZDP, LZ, LD, ERR, ERR), // MANTS
        intArrayOf(LZDP, LZ, LD, ERR, EXPBZ), // LZ
        intArrayOf(ERR, DZ, DD, ERR, EXPB), // LZDP
        intArrayOf(DDP, LD, LD, ERR, EXPB), // LD
        intArrayOf(ERR, DZ, DD, ERR, EXPBZ), // DZ
        intArrayOf(ERR, DD, DD, ERR, EXPB), // DD
        intArrayOf(ERR, DD, DD, ERR, EXPB), // DDP
        intArrayOf(ERR, EXPD, EXPD, EXPS, ERR), // EXPB
        intArrayOf(ERR, EXPD, EXPD, ERR, ERR), // EXPS
        intArrayOf(ERR, EXPD, EXPD, ERR, ERR), // EXPD
        intArrayOf(ERR, EXPDZ, EXPDZ, EXPSZ, ERR), // EXPBZ
        intArrayOf(ERR, EXPDZ, EXPDZ, ERR, ERR), // EXPSZ
        intArrayOf(ERR, EXPDZ, EXPDZ, ERR, ERR), // EXPDZ
        intArrayOf(ERR, ERR, ERR, ERR, ERR), // ERR
    )

    /** `NormalizeCharDigit`: letters are upper-cased for radixes that use them (the C locale upper-cases ASCII only). */
    private fun normalizeCharDigit(c: Char, radix: Long): Char =
        if (radix in 10..35 && c in 'a'..'z') c.uppercaseChar() else c

    /**
     * `stripzeroesnum`: drops low-order zero limbs, keeping at most the [starting] most significant limbs.
     * Returns true if it changed the number.
     */
    internal fun stripzeroesnum(pnum: WorkNum, starting: Int): Boolean {
        var fstrip = false
        var pmant = 0
        var cdigits = pnum.cdigit
        if (cdigits > starting) {
            pmant += cdigits - starting
            cdigits = starting
        }
        while (cdigits > 0 && pnum.mant[pmant] == 0) {
            pmant++
            cdigits--
            fstrip = true
        }
        if (fstrip) {
            System.arraycopy(pnum.mant, pmant, pnum.mant, 0, cdigits)
            pnum.exp += pnum.cdigit - cdigits
            pnum.cdigit = cdigits
        }
        return fstrip
    }

    /** `StringToNumber`: null if the string holds no digit. Input after an error is ignored, as upstream. */
    fun stringToNumber(ctx: RatContext, numberString: String, radix: Long, precision: Int): RpNumber? {
        var expSign = 1
        var expValue = 0
        val length = numberString.length
        val pnumret = WorkNum(length)
        pnumret.sign = 1
        pnumret.cdigit = 0
        pnumret.exp = 0
        var pmant = length - 1
        var state = START
        for (c in numberString) {
            var curChar = if (c == ctx.decimalSeparator) '.' else c
            val input = when (curChar) {
                '-', '+' -> SG
                '.' -> DP
                '0' -> ZR
                '^' -> EX
                'e' -> if (radix == 10L) EX else NZ
                else -> NZ
            }
            state = machine[state][input]
            when (state) {
                MANTS -> pnumret.sign = if (curChar == '-') -1 else 1
                EXPSZ, EXPS -> expSign = if (curChar == '-') -1 else 1
                EXPDZ, EXPD -> {
                    curChar = normalizeCharDigit(curChar, radix)
                    val pos = DIGITS.indexOf(curChar)
                    if (pos >= 0) {
                        expValue = (expValue * radix.toInt()) + pos
                    } else {
                        state = ERR
                    }
                }
                LD, DD -> {
                    if (state == LD) pnumret.exp++
                    curChar = normalizeCharDigit(curChar, radix)
                    val pos = DIGITS.indexOf(curChar)
                    if (pos >= 0 && pos < radix) {
                        pnumret.mant[pmant--] = pos
                        pnumret.exp--
                        pnumret.cdigit++
                    } else {
                        state = ERR
                    }
                }
                DZ -> pnumret.exp--
                else -> {}
            }
        }
        if (state == DZ || state == EXPDZ) {
            pnumret.cdigit = 1
            pnumret.exp = 0
            pnumret.sign = 1
        } else {
            while (pnumret.cdigit < length) {
                pnumret.cdigit++
                pnumret.exp--
            }
            pnumret.exp += expSign * expValue
        }
        if (pnumret.cdigit == 0) return null
        stripzeroesnum(pnumret, precision)
        return pnumret.freeze()
    }

    /** `StringToRat`: null if the mantissa or the exponent holds no digit. */
    fun stringToRat(
        ctx: RatContext,
        mantissaIsNegative: Boolean,
        mantissa: String,
        exponentIsNegative: Boolean,
        exponent: String,
        radix: Long,
        precision: Int,
    ): RpRat? {
        var resultRat: RpRat
        if (mantissa.isEmpty()) {
            resultRat = if (exponent.isEmpty()) ctx.rat("rat_zero") else ctx.rat("rat_one")
        } else {
            val pnummant = stringToNumber(ctx, mantissa, radix, precision) ?: return null
            resultRat = Conv.numtorat(pnummant, radix)
        }
        var expt = 0
        if (exponent.isNotEmpty()) {
            val numExp = stringToNumber(ctx, exponent, radix, precision) ?: return null
            expt = Conv.numtoi32(numExp, radix)
        }
        val pnumexp = Num.numpowi32x(Num.i32tonum(radix.toInt(), BASEX), kotlin.math.abs(expt))
        val pratexp = RpRat(pnumexp, Num.i32tonum(1, BASEX))
        if (exponentIsNegative) {
            resultRat = RatArith.divrat(ctx, resultRat, pratexp, precision)
        } else if (expt > 0) {
            resultRat = RatArith.mulrat(ctx, resultRat, pratexp, precision)
        }
        if (mantissaIsNegative) {
            resultRat = RpRat(resultRat.pp.copy(sign = resultRat.pp.sign * -1), resultRat.pq)
        }
        return resultRat
    }

    /** `NumberToString`. */
    fun numberToString(ctx: RatContext, number: RpNumber, entryFormat: NumberFormat, radix: Long, precision: Int): String {
        var pnum = number.work()
        while (true) {
            stripzeroesnum(pnum, precision + 2)
            var length = pnum.cdigit
            var exponent = pnum.exp + length // actual number of digits to the left of the decimal point
            var format = entryFormat
            if (exponent > precision && format == NumberFormat.Float) format = NumberFormat.Scientific
            if (length > precision) length = precision

            var round: WorkNum? = null
            if (!zero(pnum) && (pnum.cdigit >= precision || (length - exponent > precision && exponent >= -MAX_ZEROS_AFTER_DECIMAL))) {
                val half = Num.divnum(Num.i32tonum(radix.toInt(), radix), ctx.num("num_two"), radix, precision).work()
                round = half
                if (exponent > 0 || format == NumberFormat.Float) {
                    round.exp = pnum.exp + pnum.cdigit - round.cdigit - precision
                } else {
                    round.exp = pnum.exp + pnum.cdigit - round.cdigit - precision - exponent
                    length = precision + exponent
                }
                round.sign = pnum.sign
            }
            if (format == NumberFormat.Float) {
                if (length - exponent > precision || exponent > precision + 3) {
                    if (exponent >= -MAX_ZEROS_AFTER_DECIMAL) {
                        val r = round ?: throw NullPointerException("NumberToString reached rounding without a rounding value (null dereference upstream)")
                        r.exp -= exponent
                        length = precision + exponent
                    } else {
                        format = NumberFormat.Scientific
                    }
                } else if (length + kotlin.math.abs(exponent) < precision && round != null) {
                    round.exp -= exponent
                }
            }
            if (round != null) {
                pnum = Num.addnum(pnum.freeze(), round.freeze(), radix).work()
                val offset = (pnum.cdigit + pnum.exp) - (round.cdigit + round.exp)
                if (stripzeroesnum(pnum, offset)) continue // upstream recurses with the original format
            } else {
                stripzeroesnum(pnum, precision)
            }
            return render(ctx, pnum, format, radix, length, exponent)
        }
    }

    private fun zero(n: WorkNum): Boolean {
        for (i in 0 until n.cdigit) if (n.mant[i] != 0) return false
        return true
    }

    private fun render(ctx: RatContext, pnum: WorkNum, format: NumberFormat, radix: Long, length0: Int, exponent0: Int): String {
        var length = length0
        var exponent = exponent0
        var useSciForm = false
        var eout = exponent - 1 // displayed exponent
        var pmant = pnum.cdigit - 1
        if (format == NumberFormat.Scientific || format == NumberFormat.Engineering) {
            useSciForm = true
            if (eout != 0) {
                if (format == NumberFormat.Engineering) {
                    exponent = eout % 3
                    eout -= exponent
                    exponent++
                    if (exponent < 0) {
                        exponent += 3
                        eout -= 3
                    }
                } else {
                    exponent = 1
                }
            }
        } else {
            eout = 0
        }
        val result = StringBuilder()
        if (pnum.sign == -1 && length > 0) result.append('-')
        if (exponent <= 0 && !useSciForm) {
            result.append('0')
            result.append(ctx.decimalSeparator)
        }
        while (exponent < 0) {
            result.append('0')
            exponent++
        }
        while (length > 0) {
            exponent--
            result.append(DIGITS[pnum.mant[pmant--]])
            length--
            if (exponent == 0) result.append(ctx.decimalSeparator)
        }
        while (exponent > 0) {
            result.append('0')
            exponent--
            if (exponent == 0) result.append(ctx.decimalSeparator)
        }
        if (useSciForm) {
            result.append(if (radix == 10L) 'e' else '^')
            result.append(if (eout < 0) '-' else '+')
            eout = kotlin.math.abs(eout)
            val expString = StringBuilder()
            do {
                expString.append(DIGITS[(eout.toLong() % radix).toInt()])
                eout = (eout.toLong() / radix).toInt()
            } while (eout > 0)
            result.append(expString.reverse())
        }
        if (result.isNotEmpty() && result.last() == ctx.decimalSeparator) result.setLength(result.length - 1)
        return result.toString()
    }

    /** `RatToString`. */
    fun ratToString(ctx: RatContext, prat: RpRat, format: NumberFormat, radix: Long, precision: Int): String =
        numberToString(ctx, RatArith.ratToNumber(ctx, prat, radix, precision), format, radix, precision)
}
