// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/rat.cpp, src/CalcManager/Ratpack/support.cpp, src/CalcManager/Ratpack/conv.cpp, src/CalcManager/Ratpack/logic.cpp

package io.github.svijaykoushik.exact.calccore.ratpack

/**
 * Rational arithmetic. Upstream mutates `PRAT*` arguments in place; here every function returns the new
 * rational and leaves its arguments untouched. Rationals are never reduced unless the Microsoft code does.
 */
internal object RatArith {
    private fun RpNumber.withSign(sign: Int) = copy(sign = sign)

    private fun sign(r: RpRat): Int = r.pp.sign * r.pq.sign

    fun zerrat(a: RpRat): Boolean = Num.zernum(a.pp)

    /** `RENORMALIZE`: move negative exponents from one number to the other. */
    fun renormalize(x: RpRat): RpRat {
        var pp = x.pp
        var pq = x.pq
        if (pp.exp < 0) {
            pq = pq.copy(exp = pq.exp - pp.exp)
            pp = pp.copy(exp = 0)
        }
        if (pq.exp < 0) {
            pp = pp.copy(exp = pp.exp - pq.exp)
            pq = pq.copy(exp = 0)
        }
        return RpRat(pp, pq)
    }

    /** `trimit`: drop low limbs of both numbers beyond the working precision. */
    fun trimit(ctx: RatContext, x: RpRat, precision: Int): RpRat {
        if (ctx.trueInfinite) return x
        val pp = x.pp.work()
        val pq = x.pq.work()
        val ratio = ctx.ratio
        var trim = ratio * (minOf(pp.cdigit + pp.exp, pq.cdigit + pq.exp) - 1) - precision
        if (trim > ratio) {
            trim /= ratio
            trimOne(pp, trim)
            trimOne(pq, trim)
        }
        val t = minOf(pp.exp, pq.exp)
        pp.exp -= t
        pq.exp -= t
        return RpRat(pp.freeze(), pq.freeze())
    }

    private fun trimOne(n: WorkNum, trim: Int) {
        if (trim <= n.exp) {
            n.exp -= trim
        } else {
            System.arraycopy(n.mant, trim - n.exp, n.mant, 0, n.cdigit - trim + n.exp)
            n.cdigit -= trim - n.exp
            n.exp = 0
        }
    }

    // ---- + - * / ---------------------------------------------------------------------------

    fun mulrat(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): RpRat {
        if (!Num.zernum(a.pp)) {
            val r = RpRat(Num.mulnumx(a.pp, b.pp), Num.mulnumx(a.pq, b.pq))
            return trimit(ctx, r, precision)
        }
        return RpRat(a.pp, ctx.num("num_one"))
    }

    fun divrat(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): RpRat {
        if (!Num.zernum(a.pp)) {
            val r = RpRat(Num.mulnumx(a.pp, b.pq), Num.mulnumx(a.pq, b.pp))
            if (Num.zernum(r.pq)) throw CalcException(CalcError.DIVIDEBYZERO)
            return trimit(ctx, r, precision)
        }
        if (zerrat(b)) throw CalcException(CalcError.INDEFINITE)
        return RpRat(a.pp, ctx.num("num_one"))
    }

    fun _addrat(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): RpRat {
        if (Num.equnum(a.pq, b.pq)) {
            val pp = a.pp.withSign(a.pp.sign * a.pq.sign)
            val pq = a.pq.withSign(1)
            val bpp = b.pp.withSign(b.pp.sign * b.pq.sign)
            return RpRat(Num.addnum(pp, bpp, BASEX), pq)
        }
        val bot = Num.mulnumx(a.pq, b.pq)
        val pp = Num.mulnumx(a.pp, b.pq)
        val pq = Num.mulnumx(a.pq, b.pp)
        val sum = Num.addnum(pp, pq, BASEX)
        val t = trimit(ctx, RpRat(sum, bot), precision)
        return RpRat(t.pp.withSign(t.pp.sign * t.pq.sign), t.pq.withSign(1))
    }

    fun _subrat(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): RpRat =
        _addrat(ctx, a, RpRat(b.pp.withSign(-b.pp.sign), b.pq), precision)

    fun addrat(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): RpRat =
        _snaprat(ctx, _addrat(ctx, a, b, precision), a, b, precision)

    fun subrat(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): RpRat =
        _snaprat(ctx, _subrat(ctx, a, b, precision), a, b, precision)

    /** `_snaprat`: results far below the larger operand are zero. */
    fun _snaprat(ctx: RatContext, r: RpRat, a: RpRat, b: RpRat?, precision: Int): RpRat {
        val threshold0: RpRat = if (b == null) {
            abs(a)
        } else {
            val absA = abs(a)
            val absB = abs(b)
            if (rat_lt(ctx, absA, absB, precision)) absB else absA
        }
        val threshold = mulrat(ctx, threshold0, ctx.rat("rat_smallest"), precision)
        return if (rat_lt(ctx, abs(r), threshold, precision)) ctx.rat("rat_zero") else r
    }

    private fun abs(x: RpRat) = RpRat(x.pp.withSign(1), x.pq.withSign(1))

    /** `SMALL_ENOUGH_RAT`: the term is zero or lies far enough below 1 for the working precision. */
    fun smallEnough(ctx: RatContext, a: RpRat, precision: Int): Boolean =
        Num.zernum(a.pp) || (((a.pq.cdigit + a.pq.exp) - (a.pp.cdigit + a.pp.exp) - 1) * ctx.ratio > precision)

    /** `TRIMTOP`: truncate the numerator in the internal radix, then align the exponents. */
    fun trimtop(ctx: RatContext, x: RpRat, precision: Int): RpRat {
        if (ctx.trueInfinite) return x
        val pp = x.pp.work()
        val pq = x.pq.work()
        var trim = pp.cdigit - (precision / ctx.ratio) - 2
        if (trim > 1) {
            System.arraycopy(pp.mant, trim, pp.mant, 0, pp.cdigit - trim)
            pp.cdigit -= trim
            pp.exp += trim
        }
        trim = minOf(pp.exp, pq.exp)
        pp.exp -= trim
        pq.exp -= trim
        return RpRat(pp.freeze(), pq.freeze())
    }

    /** `LOGRAT2` */
    fun lograt2(x: RpRat): Int = (x.pp.cdigit + x.pp.exp) - (x.pq.cdigit + x.pq.exp)

    fun negate(x: RpRat): RpRat = RpRat(x.pp.copy(sign = x.pp.sign * -1), x.pq)

    // ---- comparisons -----------------------------------------------------------------------

    fun rat_equ(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): Boolean =
        Num.zernum(_addrat(ctx, RpRat(a.pp.withSign(-a.pp.sign), a.pq), b, precision).pp)

    fun rat_neq(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): Boolean = !rat_equ(ctx, a, b, precision)

    private fun diff(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): RpRat =
        _addrat(ctx, a, RpRat(b.pp.withSign(-b.pp.sign), b.pq), precision)

    fun rat_ge(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): Boolean =
        diff(ctx, a, b, precision).let { Num.zernum(it.pp) || sign(it) == 1 }

    fun rat_gt(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): Boolean =
        diff(ctx, a, b, precision).let { !Num.zernum(it.pp) && sign(it) == 1 }

    fun rat_le(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): Boolean =
        diff(ctx, a, b, precision).let { Num.zernum(it.pp) || sign(it) == -1 }

    fun rat_lt(ctx: RatContext, a: RpRat, b: RpRat, precision: Int): Boolean =
        diff(ctx, a, b, precision).let { !Num.zernum(it.pp) && sign(it) == -1 }

    // ---- gcd, integer and fractional parts -------------------------------------------------

    fun gcdrat(a: RpRat, precision: Int, ctx: RatContext): RpRat {
        val pgcd = Num.gcd(a.pp, a.pq)
        var r = a
        if (!Num.zernum(pgcd)) {
            r = RpRat(Num.divnumx(ctx, a.pp, pgcd, precision), Num.divnumx(ctx, a.pq, pgcd, precision))
        }
        return renormalize(r)
    }

    fun ratToNumber(ctx: RatContext, prat: RpRat, radix: Long, precision: Int): RpNumber {
        var scaleby = minOf(prat.pp.exp, prat.pq.exp)
        scaleby = maxOf(scaleby, 0)
        val pp = prat.pp.copy(exp = prat.pp.exp - scaleby)
        val pq = prat.pq.copy(exp = prat.pq.exp - scaleby)
        val p = Conv.nRadixxtonum(ctx, pp, radix, precision)
        val q = Conv.nRadixxtonum(ctx, pq, radix, precision)
        return Num.divnum(p, q, radix, precision)
    }

    fun flatrat(ctx: RatContext, prat: RpRat, radix: Long, precision: Int): RpRat =
        Conv.numtorat(ratToNumber(ctx, prat, radix, precision), radix)

    fun intrat(ctx: RatContext, px: RpRat, radix: Long, precision: Int): RpRat {
        if (!Num.zernum(px.pp) && !Num.equnum(px.pq, ctx.num("num_one"))) {
            val flat = flatrat(ctx, px, radix, precision)
            var pret = remrat(ctx, flat, ctx.rat("rat_one"))
            if (!Num.equnum(flat.pq, pret.pq)) pret = flatrat(ctx, pret, radix, precision)
            return flatrat(ctx, _subrat(ctx, flat, pret, precision), radix, precision)
        }
        return px
    }

    fun fracrat(ctx: RatContext, pa: RpRat, radix: Long, precision: Int): RpRat {
        var a = pa
        if (!Num.zernum(a.pp) && !Num.equnum(a.pq, ctx.num("num_one"))) a = flatrat(ctx, a, radix, precision)
        return renormalize(RpRat(Num.remnum(a.pp, a.pq, BASEX), a.pq))
    }

    fun remrat(ctx: RatContext, a: RpRat, b: RpRat): RpRat {
        if (zerrat(b)) throw CalcException(CalcError.INDEFINITE)
        val app = Num.mulnumx(a.pp, b.pq)
        val tpp = Num.mulnumx(b.pp, a.pq)
        val rem = Num.remnum(app, tpp, BASEX)
        return renormalize(RpRat(rem, Num.mulnumx(a.pq, b.pq)))
    }

    // ---- powers ----------------------------------------------------------------------------

    fun ratpowi32(ctx: RatContext, root: RpRat, power: Int, precision: Int): RpRat {
        val invertResult = power < 0
        var magnitude: Long = if (invertResult) -power.toLong() else power.toLong() and 0xFFFFFFFFL
        var lret = Conv.i32torat(1)
        var r = root
        while (magnitude > 0) {
            if (magnitude and 1L != 0L) {
                lret = RpRat(Num.mulnumx(lret.pp, r.pp), Num.mulnumx(lret.pq, r.pq))
            }
            r = mulrat(ctx, r, r, precision)
            lret = trimit(ctx, lret, precision)
            r = trimit(ctx, r, precision)
            magnitude = magnitude shr 1
        }
        return if (invertResult) RpRat(lret.pq, lret.pp) else lret
    }

    // ---- to integer ------------------------------------------------------------------------

    fun rattoi32(ctx: RatContext, prat: RpRat, radix: Long, precision: Int): Int {
        if (rat_gt(ctx, prat, ctx.rat("rat_max_i32"), precision) || rat_lt(ctx, prat, ctx.rat("rat_min_i32"), precision)) {
            throw CalcException(CalcError.DOMAIN)
        }
        val pint = intrat(ctx, prat, radix, precision)
        val whole = Num.divnumx(ctx, pint.pp, pint.pq, precision)
        return Conv.numtoi32(whole, BASEX)
    }

    fun rattoUi32(ctx: RatContext, prat: RpRat, radix: Long, precision: Int): Int {
        if (rat_gt(ctx, prat, ctx.rat("rat_dword"), precision) || rat_lt(ctx, prat, ctx.rat("rat_zero"), precision)) {
            throw CalcException(CalcError.DOMAIN)
        }
        val pint = intrat(ctx, prat, radix, precision)
        val whole = Num.divnumx(ctx, pint.pp, pint.pq, precision)
        return Conv.numtoi32(whole, BASEX)
    }
}
