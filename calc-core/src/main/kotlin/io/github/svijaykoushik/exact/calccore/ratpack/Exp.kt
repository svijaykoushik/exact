// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/exp.cpp, src/CalcManager/Ratpack/rat.cpp

package io.github.svijaykoushik.exact.calccore.ratpack

/** Exponential, logarithm, power and root of rationals. */
internal object RatExp {
    /** `_exprat`: the series for e^x. Does not terminate for arguments near 10^6 and above; use [exprat]. */
    fun _exprat(ctx: RatContext, px: RpRat, precision: Int): RpRat {
        val t = Taylor(ctx, px, precision)
        t.pret = RpRat(Num.addnum(t.pret.pp, ctx.num("num_one"), BASEX), Num.addnum(t.pret.pq, ctx.num("num_one"), BASEX))
        t.thisterm = t.pret
        t.n2 = Num.i32tonum(0, BASEX)
        do {
            t.nextTerm(px) { t.inc(); t.divNum() }
        } while (!t.smallEnough())
        return t.result()
    }

    fun exprat(ctx: RatContext, px0: RpRat, radix: Long, precision: Int): RpRat {
        var px = px0
        if (RatArith.rat_gt(ctx, px, ctx.rat("rat_max_exp"), precision) || RatArith.rat_lt(ctx, px, ctx.rat("rat_min_exp"), precision)) {
            throw CalcException(CalcError.DOMAIN)
        }
        var pwr = ctx.rat("rat_exp")
        val pint = RatArith.intrat(ctx, px, radix, precision)
        val intpwr = RatArith.rattoi32(ctx, pint, radix, precision)
        pwr = RatArith.ratpowi32(ctx, pwr, intpwr, precision)
        px = RatArith._subrat(ctx, px, pint, precision)
        return if (RatArith.rat_gt(ctx, px, ctx.rat("rat_negsmallest"), precision) && RatArith.rat_lt(ctx, px, ctx.rat("rat_smallest"), precision)) {
            pwr
        } else {
            px = _exprat(ctx, px, precision)
            RatArith.mulrat(ctx, px, pwr, precision)
        }
    }

    /** `__lograt`: the series for ln x around 1, after scaling by [_lograt]. */
    private fun __lograt(ctx: RatContext, px0: RpRat, precision: Int): RpRat {
        var px = px0
        val t = Taylor(ctx, px, precision)
        // (*px)->pq->sign *= -1; addnum(&pp, pq); restore: px = (p - q) / q
        val negQ = px.pq.copy(sign = px.pq.sign * -1)
        px = RpRat(Num.addnum(px.pp, negQ, BASEX), px.pq)
        t.pret = px
        t.thisterm = px
        t.n2 = Num.i32tonum(1, BASEX)
        px = RatArith.negate(px)
        do {
            t.nextTerm(px) { t.mulNum(); t.inc(); t.divNum() }
            px = RatArith.trimtop(ctx, px, precision)
        } while (!t.smallEnough())
        return t.result()
    }

    /** `_lograt`: natural logarithm without the snapping of [lograt]. */
    fun _lograt(ctx: RatContext, px0: RpRat, precision: Int): RpRat {
        var px = px0
        if (RatArith.rat_le(ctx, px, ctx.rat("rat_zero"), precision)) throw CalcException(CalcError.DOMAIN)
        val fneglog = RatArith.rat_lt(ctx, px, ctx.rat("rat_one"), precision)
        if (fneglog) px = RpRat(px.pq, px.pp)
        var pwr: RpRat
        if (RatArith.lograt2(px) > 1) {
            val intpwr = RatArith.lograt2(px) - 1
            px = RpRat(px.pp, px.pq.copy(exp = px.pq.exp + intpwr))
            pwr = Conv.i32torat(intpwr * BASEXPWR)
            pwr = RatArith.mulrat(ctx, pwr, ctx.rat("ln_two"), precision)
            px = RatArith.trimtop(ctx, px, precision)
        } else {
            pwr = ctx.rat("rat_zero")
        }
        var offset = ctx.rat("rat_zero")
        while (RatArith.rat_gt(ctx, px, ctx.rat("e_to_one_half"), precision)) {
            px = RatArith.divrat(ctx, px, ctx.rat("e_to_one_half"), precision)
            offset = RatArith._addrat(ctx, offset, ctx.rat("rat_one"), precision)
        }
        px = __lograt(ctx, px, precision)
        offset = RatArith.divrat(ctx, offset, ctx.rat("rat_two"), precision)
        pwr = RatArith._addrat(ctx, pwr, offset, precision)
        px = RatArith._addrat(ctx, px, pwr, precision)
        px = RatArith.trimit(ctx, px, precision)
        if (fneglog) px = RatArith.negate(px)
        return px
    }

    fun lograt(ctx: RatContext, px: RpRat, precision: Int): RpRat {
        val r = _lograt(ctx, px, precision)
        return RatArith._snaprat(ctx, r, px, null, precision)
    }

    fun log10rat(ctx: RatContext, px: RpRat, precision: Int): RpRat =
        RatArith.divrat(ctx, lograt(ctx, px, precision), ctx.rat("ln_ten"), precision)

    private fun isEven(ctx: RatContext, x: RpRat, radix: Long, precision: Int): Boolean {
        var tmp = RatArith.divrat(ctx, x, ctx.rat("rat_two"), precision)
        tmp = RatArith.fracrat(ctx, tmp, radix, precision)
        tmp = RatArith._addrat(ctx, tmp, tmp, precision)
        tmp = RatArith._subrat(ctx, tmp, ctx.rat("rat_one"), precision)
        return RatArith.rat_lt(ctx, tmp, ctx.rat("rat_zero"), precision)
    }

    fun powrat(ctx: RatContext, px: RpRat, y: RpRat, radix: Long, precision: Int): RpRat {
        if (RatArith.zerrat(px) || RatArith.zerrat(y)) return powratcomp(ctx, px, y, radix, precision)
        if (RatArith.rat_equ(ctx, y, ctx.rat("rat_one"), precision)) return px
        return try {
            powratNumeratorDenominator(ctx, px, y, radix, precision)
        } catch (e: CalcException) {
            powratcomp(ctx, px, y, radix, precision)
        }
    }

    fun powratNumeratorDenominator(ctx: RatContext, px: RpRat, y: RpRat, radix: Long, precision: Int): RpRat {
        val ratOne = ctx.rat("rat_one")
        val yNumerator = RpRat(y.pp, ctx.rat("rat_zero").pq)
        val yDenominator = RpRat(y.pq, ctx.rat("rat_zero").pq)
        var pxPow = px
        if (!RatArith.rat_equ(ctx, yNumerator, ratOne, precision)) pxPow = powratcomp(ctx, pxPow, yNumerator, radix, precision)
        if (!RatArith.rat_equ(ctx, yDenominator, ratOne, precision)) {
            val oneoveryDenom = RatArith.divrat(ctx, ratOne, yDenominator, precision)
            val originalResult = powratcomp(ctx, pxPow, oneoveryDenom, radix, precision)
            var roundedResult = originalResult
            roundedResult = if (roundedResult.pp.sign == -1) {
                RatArith._subrat(ctx, roundedResult, ctx.rat("rat_half"), precision)
            } else {
                RatArith._addrat(ctx, roundedResult, ctx.rat("rat_half"), precision)
            }
            roundedResult = RatArith.intrat(ctx, roundedResult, radix, precision)
            val roundedPower = powratcomp(ctx, roundedResult, yDenominator, radix, precision)
            return if (RatArith.rat_equ(ctx, roundedPower, pxPow, precision)) roundedResult else originalResult
        }
        return pxPow
    }

    fun powratcomp(ctx: RatContext, px0: RpRat, y: RpRat, radix: Long, precision: Int): RpRat {
        var px = px0
        var sign = px.pp.sign * px.pq.sign
        px = RpRat(px.pp.copy(sign = 1), px.pq.copy(sign = 1))
        if (RatArith.zerrat(px)) {
            if (RatArith.rat_lt(ctx, y, ctx.rat("rat_zero"), precision)) {
                throw CalcException(CalcError.DOMAIN)
            } else if (RatArith.zerrat(y)) {
                px = ctx.rat("rat_one")
                sign = 1
            }
        } else {
            val pxint = RatArith._subrat(ctx, px, ctx.rat("rat_one"), precision)
            if (RatArith.rat_gt(ctx, pxint, ctx.rat("rat_negsmallest"), precision) &&
                RatArith.rat_lt(ctx, pxint, ctx.rat("rat_smallest"), precision) && sign == 1
            ) {
                px = ctx.rat("rat_one")
                sign = 1
            } else {
                val podd = RatArith.fracrat(ctx, y, radix, precision)
                if (RatArith.rat_gt(ctx, podd, ctx.rat("rat_negsmallest"), precision) && RatArith.rat_lt(ctx, podd, ctx.rat("rat_smallest"), precision)) {
                    val iy = RatArith._subrat(ctx, y, podd, precision)
                    val inty = RatArith.rattoi32(ctx, iy, radix, precision)
                    var plnx = _lograt(ctx, px, precision)
                    plnx = RatArith.mulrat(ctx, plnx, iy, precision)
                    if (RatArith.rat_gt(ctx, plnx, ctx.rat("rat_max_exp"), precision) || RatArith.rat_lt(ctx, plnx, ctx.rat("rat_min_exp"), precision)) {
                        throw CalcException(CalcError.DOMAIN)
                    }
                    px = RatArith.ratpowi32(ctx, px, inty, precision)
                    if (inty and 1 == 0) sign = 1
                } else {
                    if (sign == -1) {
                        var pNumerator = RpRat(y.pp.copy(sign = 1), ctx.rat("rat_zero").pq)
                        var pDenominator = RpRat(y.pq.copy(sign = 1), ctx.rat("rat_zero").pq)
                        var fBadExponent = false
                        while (isEven(ctx, pNumerator, radix, precision) && isEven(ctx, pDenominator, radix, precision)) {
                            pNumerator = RatArith.divrat(ctx, pNumerator, ctx.rat("rat_two"), precision)
                            pDenominator = RatArith.divrat(ctx, pDenominator, ctx.rat("rat_two"), precision)
                        }
                        if (isEven(ctx, pDenominator, radix, precision)) fBadExponent = true
                        if (isEven(ctx, pNumerator, radix, precision)) sign = 1
                        if (fBadExponent) throw CalcException(CalcError.DOMAIN)
                    } else {
                        sign = 1
                    }
                    px = _lograt(ctx, px, precision)
                    px = RatArith.mulrat(ctx, px, y, precision)
                    px = exprat(ctx, px, radix, precision)
                }
            }
        }
        return RpRat(px.pp.copy(sign = px.pp.sign * sign), px.pq)
    }

    /** `rootrat`: the n-th root as a power with exponent 1/n. */
    fun rootrat(ctx: RatContext, py: RpRat, n: RpRat, radix: Long, precision: Int): RpRat {
        val oneovern = RatArith.divrat(ctx, ctx.rat("rat_one"), n, precision)
        return powrat(ctx, py, oneovern, radix, precision)
    }
}
