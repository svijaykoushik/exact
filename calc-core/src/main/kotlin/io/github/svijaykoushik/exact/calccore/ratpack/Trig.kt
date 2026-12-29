// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/trans.cpp, src/CalcManager/Ratpack/itrans.cpp, src/CalcManager/Ratpack/support.cpp

package io.github.svijaykoushik.exact.calccore.ratpack

/** `AngleType` of ratpak.h, in upstream order (the oracle protocol uses the ordinal). */
internal enum class AngleType { Degrees, Radians, Gradians }

/** Trigonometric and inverse trigonometric functions. */
internal object RatTrig {

    // ---- scaling (support.cpp) -----------------------------------------------------------------------

    /** `scale`: reduce [px] modulo [scalefact]. */
    fun scale(ctx: RatContext, px: RpRat, scalefact: RpRat, radix: Long, precision0: Int): RpRat {
        var precision = precision0
        var pret = px
        val logscale = ctx.ratio * ((pret.pp.cdigit + pret.pp.exp) - (pret.pq.cdigit + pret.pq.exp))
        if (logscale > 0) precision += logscale
        pret = RatArith.divrat(ctx, pret, scalefact, precision)
        pret = RatArith.intrat(ctx, pret, radix, precision)
        pret = RatArith.mulrat(ctx, pret, scalefact, precision)
        pret = RatArith.negate(pret)
        return RatArith._addrat(ctx, px, pret, precision)
    }

    /** `scale2pi`: reduce [px] modulo 2π, computing a longer 2π when the argument is large. */
    fun scale2pi(ctx: RatContext, px: RpRat, radix: Long, precision0: Int): RpRat {
        var precision = precision0
        var pret = px
        val myTwoPi: RpRat
        val logscale = ctx.ratio * ((pret.pp.cdigit + pret.pp.exp) - (pret.pq.cdigit + pret.pq.exp))
        if (logscale > 0) {
            precision += logscale
            var t = asinrat(ctx, ctx.rat("rat_half"), radix, precision)
            t = RatArith.mulrat(ctx, t, ctx.rat("rat_six"), precision)
            myTwoPi = RatArith.mulrat(ctx, t, ctx.rat("rat_two"), precision)
        } else {
            myTwoPi = ctx.rat("two_pi")
        }
        pret = RatArith.divrat(ctx, pret, myTwoPi, precision)
        pret = RatArith.intrat(ctx, pret, radix, precision)
        pret = RatArith.mulrat(ctx, pret, myTwoPi, precision)
        pret = RatArith.negate(pret)
        return RatArith._addrat(ctx, px, pret, precision)
    }

    fun scalerat(ctx: RatContext, pa: RpRat, angle: AngleType, radix: Long, precision: Int): RpRat = when (angle) {
        AngleType.Radians -> scale2pi(ctx, pa, radix, precision)
        AngleType.Degrees -> scale(ctx, pa, ctx.rat("rat_360"), radix, precision)
        AngleType.Gradians -> scale(ctx, pa, ctx.rat("rat_400"), radix, precision)
    }

    /** `inbetween`: clamp [px] to [-range, range]. */
    private fun inbetween(ctx: RatContext, px: RpRat, range: RpRat, precision: Int): RpRat {
        if (RatArith.rat_gt(ctx, px, range, precision)) return range
        val neg = RatArith.negate(range)
        // upstream flips the sign of `range`, compares, and on success copies the flipped range
        if (RatArith.rat_lt(ctx, px, neg, precision)) return neg
        return px
    }

    private fun clampSmall(ctx: RatContext, px: RpRat, precision: Int): RpRat {
        val x = inbetween(ctx, px, ctx.rat("rat_one"), precision)
        return if (RatArith.rat_le(ctx, x, ctx.rat("rat_smallest"), precision) && RatArith.rat_ge(ctx, x, ctx.rat("rat_negsmallest"), precision)) {
            ctx.rat("rat_zero")
        } else {
            x
        }
    }

    // ---- sine, cosine, tangent (trans.cpp) -----------------------------------------------------------

    fun _sinrat(ctx: RatContext, px: RpRat, precision: Int): RpRat {
        val t = Taylor(ctx, px, precision)
        t.pret = px
        t.thisterm = px
        t.n2 = ctx.num("num_one")
        t.xx = RatArith.negate(t.xx)
        do {
            t.nextTerm(t.xx) { t.inc(); t.divNum(); t.inc(); t.divNum() }
        } while (!t.smallEnough())
        return clampSmall(ctx, t.result(), precision)
    }

    fun sinrat(ctx: RatContext, px: RpRat, radix: Long, precision: Int): RpRat =
        _sinrat(ctx, scale2pi(ctx, px, radix, precision), precision)

    /** Reduction shared by the angle-unit variants: the argument as a multiple of π (or unchanged in radians). */
    private fun toRadians(ctx: RatContext, pa0: RpRat, angle: AngleType, half: String, full: String, precision: Int, cosine: Boolean, tangent: Boolean): RpRat {
        var pa = pa0
        if (angle == AngleType.Radians) return pa
        if (RatArith.rat_gt(ctx, pa, ctx.rat(half), precision)) {
            pa = when {
                cosine -> RatArith._subrat(ctx, ctx.rat(full), pa, precision)
                tangent -> RatArith._subrat(ctx, pa, ctx.rat(half), precision)
                else -> RatArith._subrat(ctx, pa, ctx.rat(full), precision)
            }
        }
        pa = RatArith.divrat(ctx, pa, ctx.rat(half), precision)
        return RatArith.mulrat(ctx, pa, ctx.rat("pi"), precision)
    }

    private fun halfFull(angle: AngleType, tangent: Boolean): Pair<String, String> = when (angle) {
        AngleType.Degrees -> "rat_180" to "rat_360"
        AngleType.Gradians -> "rat_200" to "rat_400"
        AngleType.Radians -> "" to ""
    }

    fun sinanglerat(ctx: RatContext, pa: RpRat, angle: AngleType, radix: Long, precision: Int): RpRat {
        val scaled = scalerat(ctx, pa, angle, radix, precision)
        val (half, full) = halfFull(angle, false)
        return _sinrat(ctx, toRadians(ctx, scaled, angle, half, full, precision, cosine = false, tangent = false), precision)
    }

    fun _cosrat(ctx: RatContext, px: RpRat, radix: Long, precision: Int): RpRat {
        val t = Taylor(ctx, px, precision)
        t.pret = RpRat(Num.i32tonum(1, radix), Num.i32tonum(1, radix))
        t.thisterm = t.pret
        t.n2 = Num.i32tonum(0, radix)
        t.xx = RatArith.negate(t.xx)
        do {
            t.nextTerm(t.xx) { t.inc(); t.divNum(); t.inc(); t.divNum() }
        } while (!t.smallEnough())
        return clampSmall(ctx, t.result(), precision)
    }

    fun cosrat(ctx: RatContext, px: RpRat, radix: Long, precision: Int): RpRat =
        _cosrat(ctx, scale2pi(ctx, px, radix, precision), radix, precision)

    fun cosanglerat(ctx: RatContext, pa: RpRat, angle: AngleType, radix: Long, precision: Int): RpRat {
        val scaled = scalerat(ctx, pa, angle, radix, precision)
        val (half, full) = halfFull(angle, false)
        return _cosrat(ctx, toRadians(ctx, scaled, angle, half, full, precision, cosine = true, tangent = false), radix, precision)
    }

    fun _tanrat(ctx: RatContext, px: RpRat, radix: Long, precision: Int): RpRat {
        val s = _sinrat(ctx, px, precision)
        val c = _cosrat(ctx, px, radix, precision)
        if (RatArith.zerrat(c)) throw CalcException(CalcError.DOMAIN)
        return RatArith.divrat(ctx, s, c, precision)
    }

    fun tanrat(ctx: RatContext, px: RpRat, radix: Long, precision: Int): RpRat =
        _tanrat(ctx, scale2pi(ctx, px, radix, precision), radix, precision)

    fun tananglerat(ctx: RatContext, pa: RpRat, angle: AngleType, radix: Long, precision: Int): RpRat {
        val scaled = scalerat(ctx, pa, angle, radix, precision)
        val (half, full) = halfFull(angle, true)
        return _tanrat(ctx, toRadians(ctx, scaled, angle, half, full, precision, cosine = false, tangent = true), radix, precision)
    }

    // ---- inverse functions (itrans.cpp) --------------------------------------------------------------

    fun ascalerat(ctx: RatContext, pa: RpRat, angle: AngleType, precision: Int): RpRat = when (angle) {
        AngleType.Radians -> pa
        AngleType.Degrees -> RatArith.mulrat(ctx, RatArith.divrat(ctx, pa, ctx.rat("two_pi"), precision), ctx.rat("rat_360"), precision)
        AngleType.Gradians -> RatArith.mulrat(ctx, RatArith.divrat(ctx, pa, ctx.rat("two_pi"), precision), ctx.rat("rat_400"), precision)
    }

    private fun sign(x: RpRat) = x.pp.sign * x.pq.sign

    private fun withSign(x: RpRat, ppSign: Int) = RpRat(x.pp.copy(sign = ppSign), x.pq.copy(sign = 1))

    fun _asinrat(ctx: RatContext, px: RpRat, precision: Int): RpRat {
        val t = Taylor(ctx, px, precision)
        t.pret = px
        t.thisterm = px
        t.n2 = ctx.num("num_one")
        do {
            t.nextTerm(t.xx) { t.mulNum(); t.mulNum(); t.inc(); t.divNum(); t.inc(); t.divNum() }
        } while (!t.smallEnough())
        return t.result()
    }

    fun asinrat(ctx: RatContext, px0: RpRat, radix: Long, precision: Int): RpRat {
        val sgn = sign(px0)
        var px = withSign(px0, 1)
        val phack = RatArith._subrat(ctx, px, ctx.rat("rat_one"), precision)
        if (RatArith.rat_le(ctx, phack, ctx.rat("rat_smallest"), precision) && RatArith.rat_ge(ctx, phack, ctx.rat("rat_negsmallest"), precision)) {
            px = ctx.rat("pi_over_two")
        } else if (RatArith.rat_gt(ctx, px, ctx.rat("pt_eight_five"), precision)) {
            if (RatArith.rat_gt(ctx, px, ctx.rat("rat_one"), precision)) {
                px = RatArith._subrat(ctx, px, ctx.rat("rat_one"), precision)
                if (RatArith.rat_gt(ctx, px, ctx.rat("rat_smallest"), precision)) throw CalcException(CalcError.DOMAIN) else px = ctx.rat("rat_one")
            }
            val pret = px
            px = RatArith.mulrat(ctx, px, pret, precision)
            px = RatArith.negate(px)
            px = RatArith._addrat(ctx, px, ctx.rat("rat_one"), precision)
            px = RatExp.rootrat(ctx, px, ctx.rat("rat_two"), radix, precision)
            px = _asinrat(ctx, px, precision)
            px = RatArith.negate(px)
            px = RatArith._addrat(ctx, px, ctx.rat("pi_over_two"), precision)
        } else {
            px = _asinrat(ctx, px, precision)
        }
        return withSign(px, sgn)
    }

    fun asinanglerat(ctx: RatContext, pa: RpRat, angle: AngleType, radix: Long, precision: Int): RpRat =
        ascalerat(ctx, asinrat(ctx, pa, radix, precision), angle, precision)

    fun acosrat(ctx: RatContext, px0: RpRat, radix: Long, precision: Int): RpRat {
        val sgn = sign(px0)
        var px = withSign(px0, 1)
        if (RatArith.rat_equ(ctx, px, ctx.rat("rat_one"), precision)) {
            return if (sgn == -1) ctx.rat("pi") else ctx.rat("rat_zero")
        }
        px = RpRat(px.pp.copy(sign = sgn), px.pq)
        px = asinrat(ctx, px, radix, precision)
        px = RatArith.negate(px)
        return RatArith._addrat(ctx, px, ctx.rat("pi_over_two"), precision)
    }

    fun acosanglerat(ctx: RatContext, pa: RpRat, angle: AngleType, radix: Long, precision: Int): RpRat =
        ascalerat(ctx, acosrat(ctx, pa, radix, precision), angle, precision)

    fun _atanrat(ctx: RatContext, px: RpRat, precision: Int): RpRat {
        val t = Taylor(ctx, px, precision)
        t.pret = px
        t.thisterm = px
        t.n2 = ctx.num("num_one")
        t.xx = RatArith.negate(t.xx)
        do {
            t.nextTerm(t.xx) { t.mulNum(); t.inc(); t.inc(); t.divNum() }
        } while (!t.smallEnough())
        return t.result()
    }

    fun atanrat(ctx: RatContext, px0: RpRat, radix: Long, precision: Int): RpRat {
        val sgn = sign(px0)
        var px = withSign(px0, 1)
        if (RatArith.rat_gt(ctx, px, ctx.rat("pt_eight_five"), precision)) {
            if (RatArith.rat_gt(ctx, px, ctx.rat("rat_two"), precision)) {
                px = withSign(px, sgn)
                var tmpx = RatArith.divrat(ctx, ctx.rat("rat_one"), px, precision)
                tmpx = _atanrat(ctx, tmpx, precision)
                tmpx = withSign(tmpx, sgn)
                px = RatArith._subrat(ctx, ctx.rat("pi_over_two"), tmpx, precision)
            } else {
                px = RpRat(px.pp.copy(sign = sgn), px.pq)
                var tmpx = RatArith.mulrat(ctx, px, px, precision)
                tmpx = RatArith._addrat(ctx, tmpx, ctx.rat("rat_one"), precision)
                tmpx = RatExp.rootrat(ctx, tmpx, ctx.rat("rat_two"), radix, precision)
                px = RatArith.divrat(ctx, px, tmpx, precision)
                px = asinrat(ctx, px, radix, precision)
                px = withSign(px, sgn)
            }
        } else {
            px = withSign(px, sgn)
            px = _atanrat(ctx, px, precision)
        }
        if (RatArith.rat_gt(ctx, px, ctx.rat("pi_over_two"), precision)) {
            px = RatArith._subrat(ctx, px, ctx.rat("pi"), precision)
        }
        return px
    }

    fun atananglerat(ctx: RatContext, pa: RpRat, angle: AngleType, radix: Long, precision: Int): RpRat =
        ascalerat(ctx, atanrat(ctx, pa, radix, precision), angle, precision)
}
