// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/transh.cpp, src/CalcManager/Ratpack/itransh.cpp

package io.github.svijaykoushik.exact.calccore.ratpack

/** Hyperbolic functions and their inverses. */
internal object RatHyp {
    private fun isValidForHypFunc(ctx: RatContext, px: RpRat, precision: Int): Boolean {
        val ptmp = RatArith.divrat(ctx, ctx.rat("rat_min_exp"), ctx.rat("rat_ten"), precision)
        return !RatArith.rat_lt(ctx, px, ptmp, precision)
    }

    private fun _sinhrat(ctx: RatContext, px: RpRat, precision: Int): RpRat {
        if (!isValidForHypFunc(ctx, px, precision)) throw CalcException(CalcError.DOMAIN)
        val t = Taylor(ctx, px, precision)
        t.pret = px
        t.thisterm = px
        t.n2 = ctx.num("num_one")
        do {
            t.nextTerm(t.xx) { t.inc(); t.divNum(); t.inc(); t.divNum() }
        } while (!t.smallEnough())
        return t.result()
    }

    fun sinhrat(ctx: RatContext, px: RpRat, radix: Long, precision: Int): RpRat {
        if (RatArith.rat_ge(ctx, px, ctx.rat("rat_one"), precision)) {
            val e = RatExp.exprat(ctx, px, radix, precision)
            val eNeg = RatExp.exprat(ctx, RatArith.negate(px), radix, precision)
            return RatArith.divrat(ctx, RatArith._subrat(ctx, e, eNeg, precision), ctx.rat("rat_two"), precision)
        }
        return _sinhrat(ctx, px, precision)
    }

    private fun _coshrat(ctx: RatContext, px: RpRat, radix: Long, precision: Int): RpRat {
        if (!isValidForHypFunc(ctx, px, precision)) throw CalcException(CalcError.DOMAIN)
        val t = Taylor(ctx, px, precision)
        t.pret = RpRat(Num.i32tonum(1, radix), Num.i32tonum(1, radix))
        t.thisterm = t.pret
        t.n2 = Num.i32tonum(0, radix)
        do {
            t.nextTerm(t.xx) { t.inc(); t.divNum(); t.inc(); t.divNum() }
        } while (!t.smallEnough())
        return t.result()
    }

    fun coshrat(ctx: RatContext, px0: RpRat, radix: Long, precision: Int): RpRat {
        var px = RpRat(px0.pp.copy(sign = 1), px0.pq.copy(sign = 1))
        px = if (RatArith.rat_ge(ctx, px, ctx.rat("rat_one"), precision)) {
            val e = RatExp.exprat(ctx, px, radix, precision)
            val eNeg = RatExp.exprat(ctx, RatArith.negate(px), radix, precision)
            RatArith.divrat(ctx, RatArith._addrat(ctx, e, eNeg, precision), ctx.rat("rat_two"), precision)
        } else {
            _coshrat(ctx, px, radix, precision)
        }
        if (RatArith.rat_lt(ctx, px, ctx.rat("rat_one"), precision)) px = ctx.rat("rat_one")
        return px
    }

    fun tanhrat(ctx: RatContext, px: RpRat, radix: Long, precision: Int): RpRat {
        val s = sinhrat(ctx, px, radix, precision)
        val c = coshrat(ctx, px, radix, precision)
        return RpRat(Num.mulnumx(s.pp, c.pq), Num.mulnumx(s.pq, c.pp))
    }

    fun asinhrat(ctx: RatContext, px0: RpRat, radix: Long, precision: Int): RpRat {
        var px = px0
        val negEightFive = RatArith.negate(ctx.rat("pt_eight_five"))
        if (RatArith.rat_gt(ctx, px, ctx.rat("pt_eight_five"), precision) || RatArith.rat_lt(ctx, px, negEightFive, precision)) {
            var ptmp = RatArith.mulrat(ctx, px, px, precision)
            ptmp = RatArith._addrat(ctx, ptmp, ctx.rat("rat_one"), precision)
            ptmp = RatExp.rootrat(ctx, ptmp, ctx.rat("rat_two"), radix, precision)
            px = RatArith._addrat(ctx, px, ptmp, precision)
            return RatExp._lograt(ctx, px, precision)
        }
        val t = Taylor(ctx, px, precision)
        t.xx = RatArith.negate(t.xx)
        t.pret = px
        t.thisterm = px
        t.n2 = ctx.num("num_one")
        do {
            t.nextTerm(t.xx) { t.mulNum(); t.mulNum(); t.inc(); t.divNum(); t.inc(); t.divNum() }
        } while (!t.smallEnough())
        return t.result()
    }

    fun acoshrat(ctx: RatContext, px: RpRat, radix: Long, precision: Int): RpRat {
        if (RatArith.rat_lt(ctx, px, ctx.rat("rat_one"), precision)) throw CalcException(CalcError.DOMAIN)
        var ptmp = RatArith.mulrat(ctx, px, px, precision)
        ptmp = RatArith._subrat(ctx, ptmp, ctx.rat("rat_one"), precision)
        ptmp = RatExp.rootrat(ctx, ptmp, ctx.rat("rat_two"), radix, precision)
        return RatExp._lograt(ctx, RatArith._addrat(ctx, px, ptmp, precision), precision)
    }

    fun atanhrat(ctx: RatContext, px0: RpRat, precision: Int): RpRat {
        val ptmp = RatArith._subrat(ctx, px0, ctx.rat("rat_one"), precision)
        var px = RatArith._addrat(ctx, px0, ctx.rat("rat_one"), precision)
        px = RatArith.divrat(ctx, px, ptmp, precision)
        px = RatArith.negate(px)
        px = RatExp._lograt(ctx, px, precision)
        return RatArith.divrat(ctx, px, ctx.rat("rat_two"), precision)
    }
}
