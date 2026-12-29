// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/fact.cpp

package io.github.svijaykoushik.exact.calccore.ratpack

/** Factorial and the gamma function it uses for non-integers. */
internal object RatFact {
    /** `LOGRATRADIX`: integral part of the log of a rational in the working radix, accurate to within `g_ratio`. */
    private fun logratradix(ctx: RatContext, x: RpRat): Int =
        (x.pp.cdigit + x.pp.exp) * ctx.ratio - (x.pq.cdigit + x.pq.exp) * ctx.ratio

    private fun _gamma(ctx: RatContext, pn0: RpRat, radix: Long, precision0: Int): RpRat {
        var pn = pn0
        var precision = precision0
        val one = ctx.rat("rat_one")
        val two = ctx.rat("rat_two")
        var ratprec = Conv.i32torat(precision)
        var a = Conv.i32torat(radix.toInt())
        a = RatExp._lograt(ctx, a, precision)
        a = RatArith.mulrat(ctx, a, ratprec, precision)
        a = RatArith._addrat(ctx, a, two, precision)
        var tmp = RatExp._lograt(ctx, a, precision)
        tmp = RatArith.mulrat(ctx, tmp, pn, precision)
        a = RatArith._addrat(ctx, a, tmp, precision)
        a = RatArith._addrat(ctx, a, one, precision)
        tmp = pn
        var onePtFive = Conv.i32torat(3)
        onePtFive = RatArith.divrat(ctx, onePtFive, two, precision)
        tmp = RatArith._addrat(ctx, tmp, onePtFive, precision)
        var term = RatExp.powratcomp(ctx, a, tmp, radix, precision)
        tmp = RatExp.exprat(ctx, a, radix, precision)
        term = RatArith.mulrat(ctx, term, tmp, precision)
        term = RatExp._lograt(ctx, term, precision)
        val ratRadix = Conv.i32torat(radix.toInt())
        tmp = RatExp._lograt(ctx, ratRadix, precision)
        term = RatArith._subrat(ctx, term, tmp, precision)
        precision += RatArith.rattoi32(ctx, term, radix, precision)
        var factorial = one
        var count = Num.i32tonum(0, BASEX)
        val mpy = RatExp.powratcomp(ctx, a, pn, radix, precision)
        val a2 = RatArith.mulrat(ctx, a, a, precision)
        var sum = RatArith.divrat(ctx, one, pn, precision)
        tmp = RatArith._addrat(ctx, pn, one, precision)
        term = RatArith.divrat(ctx, a, tmp, precision)
        sum = RatArith._subrat(ctx, sum, term, precision)
        ratprec = RatArith.negate(ratprec)
        var err = RatExp.powratcomp(ctx, ratRadix, ratprec, radix, precision)
        err = RatArith.divrat(ctx, err, ratRadix, precision)
        term = two
        while (!RatArith.zerrat(term) && RatArith.rat_gt(ctx, term, err, precision)) {
            pn = RatArith._addrat(ctx, pn, two, precision)
            count = incNum(ctx, count)
            factorial = RpRat(Num.mulnumx(factorial.pp, count), factorial.pq)
            count = incNum(ctx, count)
            factorial = RpRat(Num.mulnumx(factorial.pp, count), factorial.pq)
            factorial = RatArith.divrat(ctx, factorial, a2, precision)
            tmp = RatArith._addrat(ctx, pn, one, precision)
            term = RpRat(count, ctx.num("num_one"))
            term = RatArith._addrat(ctx, term, one, precision)
            term = RatArith.mulrat(ctx, term, tmp, precision)
            tmp = RatArith.divrat(ctx, a, term, precision)
            term = RatArith.divrat(ctx, one, pn, precision)
            term = RatArith._subrat(ctx, term, tmp, precision)
            term = RatArith.divrat(ctx, term, factorial, precision)
            sum = RatArith._addrat(ctx, sum, term, precision)
            term = RpRat(term.pp.copy(sign = 1), term.pq.copy(sign = 1))
        }
        return RatArith.mulrat(ctx, sum, mpy, precision)
    }

    fun factrat(ctx: RatContext, px0: RpRat, radix: Long, precision: Int): RpRat {
        var px = px0
        if (RatArith.rat_gt(ctx, px, ctx.rat("rat_max_fact"), precision) || RatArith.rat_lt(ctx, px, ctx.rat("rat_min_fact"), precision)) {
            throw CalcException(CalcError.OVERFLOW)
        }
        var fact = ctx.rat("rat_one")
        val negRatOne = RatArith.negate(ctx.rat("rat_one"))
        val frac = RatArith.fracrat(ctx, px, radix, precision)
        if ((RatArith.zerrat(frac) || (logratradix(ctx, frac) <= -precision)) && (px.pp.sign * px.pq.sign == -1)) {
            throw CalcException(CalcError.DOMAIN)
        }
        while (RatArith.rat_gt(ctx, px, ctx.rat("rat_zero"), precision) && (logratradix(ctx, px) > -precision)) {
            fact = RatArith.mulrat(ctx, fact, px, precision)
            px = RatArith._subrat(ctx, px, ctx.rat("rat_one"), precision)
        }
        if (logratradix(ctx, px) <= -precision) {
            px = ctx.rat("rat_zero")
            fact = RatArith.intrat(ctx, fact, radix, precision)
        }
        while (RatArith.rat_lt(ctx, px, negRatOne, precision)) {
            px = RatArith._addrat(ctx, px, ctx.rat("rat_one"), precision)
            fact = RatArith.divrat(ctx, fact, px, precision)
        }
        return if (RatArith.rat_neq(ctx, px, ctx.rat("rat_zero"), precision)) {
            px = RatArith._addrat(ctx, px, ctx.rat("rat_one"), precision)
            px = _gamma(ctx, px, radix, precision)
            RatArith.mulrat(ctx, px, fact, precision)
        } else {
            fact
        }
    }
}
