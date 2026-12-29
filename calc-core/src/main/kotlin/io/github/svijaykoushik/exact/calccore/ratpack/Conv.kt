// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/conv.cpp

package io.github.svijaykoushik.exact.calccore.ratpack

/** Conversions between integers, numbers in a radix, internal-radix numbers and rationals. */
internal object Conv {
    fun i32torat(value: Int): RpRat = RpRat(Num.i32tonum(value, BASEX), Num.i32tonum(1, BASEX))

    fun Ui32torat(value: Int): RpRat = RpRat(Num.Ui32tonum(value, BASEX), Num.i32tonum(1, BASEX))

    /** `numtorat`: a number in [radix] as a rational over internal-radix numbers. */
    fun numtorat(pin: RpNumber, radix: Long): RpRat {
        val pnRadixn = pin.work()
        val qnRadixn = Num.i32tonumWork(1, radix)
        if (pnRadixn.exp < 0) {
            qnRadixn.exp -= pnRadixn.exp
            pnRadixn.exp = 0
        }
        return RpRat(numtonRadixx(pnRadixn.freeze(), radix), numtonRadixx(qnRadixn.freeze(), radix))
    }

    /** `nRadixxtonum`: an internal-radix number as a number in [radix]. */
    fun nRadixxtonum(ctx: RatContext, a: RpNumber, radix: Long, precision: Int): RpNumber {
        var sum = Num.i32tonumWork(0, radix).freeze()
        // `i32tonum(BASEX, radix)`: BASEX as int32_t is INT_MIN, so this number carries sign -1.
        var powofnRadix = Num.i32tonum(BASEX.toInt(), radix)
        var cdigits = (precision + 1).toLong() and 0xFFFFFFFFL // uint32_t
        if (cdigits > a.cdigit.toLong()) cdigits = a.cdigit.toLong()
        powofnRadix = Num.numpowi32(ctx, powofnRadix, a.exp + (a.cdigit - cdigits.toInt()), radix, precision)
        var ptr = a.cdigit - 1
        while (cdigits > 0) {
            var bitmask = (BASEX / 2).toUInt()
            while (bitmask > 0u) {
                sum = Num.addnum(sum, sum, radix)
                if ((a.limb(ptr).toUInt() and bitmask) != 0u) {
                    val m = sum.limbs()
                    m[0] = m[0] or 1
                    sum = RpNumber(sum.sign, sum.exp, m)
                }
                bitmask /= 2u
            }
            ptr--
            cdigits--
        }
        sum = Num.mulnum(sum, powofnRadix, radix)
        return RpNumber(a.sign, sum.exp, sum.limbs())
    }

    /** `numtonRadixx`: a number in [radix] as an internal-radix number. */
    fun numtonRadixx(a: RpNumber, radix: Long): RpNumber {
        var pnumret = Num.i32tonum(0, BASEX)
        var numRadix = Num.i32tonum(radix.toInt(), BASEX)
        var ptrdigit = a.cdigit - 1
        for (idigit in 0 until a.cdigit) {
            pnumret = Num.mulnumx(pnumret, numRadix)
            val thisdigit = Num.i32tonum(a.limbs()[ptrdigit--], BASEX)
            pnumret = Num.addnum(pnumret, thisdigit, BASEX)
        }
        numRadix = Num.numpowi32x(numRadix, a.exp)
        pnumret = Num.mulnumx(pnumret, numRadix)
        return RpNumber(a.sign, pnumret.exp, pnumret.limbs())
    }

    /** `numtoi32`: wraps on overflow like upstream's `int32_t` arithmetic. */
    fun numtoi32(pnum: RpNumber, radix: Long): Int {
        var lret = 0
        val r = radix.toInt()
        var pmant = pnum.cdigit - 1
        var expt = pnum.exp
        var length = pnum.cdigit
        while (length > 0 && length + expt > 0) {
            lret *= r
            lret += pnum.limbs()[pmant--]
            length--
        }
        while (expt-- > 0) lret *= r
        lret *= pnum.sign
        return lret
    }

    fun i32factnum(ini32: Int, radix: Long): RpNumber {
        var n = ini32
        var lret = Num.i32tonum(1, radix)
        while (n > 0) {
            lret = Num.mulnum(lret, Num.i32tonum(n--, radix), radix)
        }
        return lret
    }

    fun i32prodnum(start: Int, stop: Int, radix: Long): RpNumber {
        var s = start
        var lret = Num.i32tonum(1, radix)
        while (s <= stop) {
            if (s != 0) lret = Num.mulnum(lret, Num.i32tonum(s, radix), radix)
            s++
        }
        return lret
    }
}
