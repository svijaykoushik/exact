// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/logic.cpp, src/CalcManager/Ratpack/conv.cpp

package io.github.svijaykoushik.exact.calccore.ratpack

/** Bitwise operations, shifts, modulo and the 64-bit conversion built on them. */
internal object RatLogic {
    private enum class BoolFunc { AND, OR, XOR }

    fun lshrat(ctx: RatContext, pa0: RpRat, b: RpRat, radix: Long, precision: Int): RpRat {
        val pa = RatArith.intrat(ctx, pa0, radix, precision)
        if (Num.zernum(pa.pp)) return pa
        checkShift(ctx, b, precision)
        val intb = RatArith.rattoi32(ctx, b, radix, precision)
        val pwr = RatArith.ratpowi32(ctx, ctx.rat("rat_two"), intb, precision)
        return RatArith.mulrat(ctx, pa, pwr, precision)
    }

    fun rshrat(ctx: RatContext, pa0: RpRat, b: RpRat, radix: Long, precision: Int): RpRat {
        val pa = RatArith.intrat(ctx, pa0, radix, precision)
        if (Num.zernum(pa.pp)) return pa
        checkShift(ctx, b, precision)
        val intb = RatArith.rattoi32(ctx, b, radix, precision)
        val pwr = RatArith.ratpowi32(ctx, ctx.rat("rat_two"), intb, precision)
        return RatArith.divrat(ctx, pa, pwr, precision)
    }

    private fun checkShift(ctx: RatContext, b: RpRat, precision: Int) {
        if (RatArith.rat_gt(ctx, b, ctx.rat("rat_max_exp"), precision) || RatArith.rat_lt(ctx, b, ctx.rat("rat_min_exp"), precision)) {
            throw CalcException(CalcError.DOMAIN)
        }
    }

    fun andrat(ctx: RatContext, pa: RpRat, b: RpRat, radix: Long, precision: Int): RpRat = boolrat(ctx, pa, b, BoolFunc.AND, radix, precision)
    fun orrat(ctx: RatContext, pa: RpRat, b: RpRat, radix: Long, precision: Int): RpRat = boolrat(ctx, pa, b, BoolFunc.OR, radix, precision)
    fun xorrat(ctx: RatContext, pa: RpRat, b: RpRat, radix: Long, precision: Int): RpRat = boolrat(ctx, pa, b, BoolFunc.XOR, radix, precision)

    private fun boolrat(ctx: RatContext, pa0: RpRat, b: RpRat, func: BoolFunc, radix: Long, precision: Int): RpRat {
        val pa = RatArith.intrat(ctx, pa0, radix, precision)
        val tmp = RatArith.intrat(ctx, b, radix, precision)
        return RpRat(boolnum(pa.pp, tmp.pp, func), pa.pq)
    }

    private fun boolnum(a: RpNumber, b: RpNumber, func: BoolFunc): RpNumber {
        var cdigits = maxOf(a.cdigit + a.exp, b.cdigit + b.exp) - minOf(a.exp, b.exp)
        val c = WorkNum(cdigits)
        c.exp = minOf(a.exp, b.exp)
        var mexp = c.exp
        c.cdigit = cdigits
        var pcha = 0
        var pchb = 0
        var pchc = 0
        val am = a.limbs()
        val bm = b.limbs()
        while (cdigits > 0) {
            val da = if (mexp >= a.exp && cdigits + a.exp - c.exp > c.cdigit - a.cdigit) am[pcha++] else 0
            val db = if (mexp >= b.exp && cdigits + b.exp - c.exp > c.cdigit - b.cdigit) bm[pchb++] else 0
            c.mant[pchc++] = when (func) {
                BoolFunc.AND -> da and db
                BoolFunc.OR -> da or db
                BoolFunc.XOR -> da xor db
            }
            cdigits--
            mexp++
        }
        c.sign = a.sign
        while (c.cdigit > 1 && c.mant[--pchc] == 0) c.cdigit--
        return c.freeze()
    }

    /** `modrat`: remainder with the sign of the divisor; a zero divisor leaves the dividend unchanged. */
    fun modrat(ctx: RatContext, pa: RpRat, b: RpRat): RpRat {
        if (RatArith.zerrat(b)) return pa
        val signA = pa.pp.sign * pa.pq.sign
        val signB = b.pp.sign * b.pq.sign
        val needAdjust = if (signA == -1) signB == 1 else signB == -1
        val app = Num.mulnumx(pa.pp, b.pq)
        val tpp = Num.mulnumx(b.pp, pa.pq)
        var r = RpRat(Num.remnum(app, tpp, BASEX), Num.mulnumx(pa.pq, b.pq))
        if (needAdjust && !RatArith.zerrat(r)) r = RatArith._addrat(ctx, r, b, BASEX.toInt())
        return RatArith.renormalize(r)
    }

    /** `rattoUi64`: two unsigned 32-bit halves joined into a 64-bit pattern. */
    fun rattoUi64(ctx: RatContext, prat: RpRat, radix: Long, precision: Int): Long {
        var pint = andrat(ctx, prat, ctx.rat("rat_dword"), radix, precision)
        val lo = RatArith.rattoUi32(ctx, pint, radix, precision)
        pint = rshrat(ctx, prat, Conv.i32torat(32), radix, precision)
        pint = RatArith.intrat(ctx, pint, radix, precision)
        pint = andrat(ctx, pint, ctx.rat("rat_dword"), radix, precision)
        val hi = RatArith.rattoUi32(ctx, pint, radix, precision)
        return (hi.toLong() shl 32) or (lo.toLong() and 0xFFFFFFFFL)
    }
}
