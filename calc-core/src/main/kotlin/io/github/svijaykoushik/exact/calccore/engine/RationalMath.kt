// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CEngine/RationalMath.cpp, src/CalcManager/Header Files/RationalMath.h

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.AngleType
import io.github.svijaykoushik.exact.calccore.ratpack.RatArith
import io.github.svijaykoushik.exact.calccore.ratpack.RatContext
import io.github.svijaykoushik.exact.calccore.ratpack.RatExp
import io.github.svijaykoushik.exact.calccore.ratpack.RatFact
import io.github.svijaykoushik.exact.calccore.ratpack.RatHyp
import io.github.svijaykoushik.exact.calccore.ratpack.RatLogic
import io.github.svijaykoushik.exact.calccore.ratpack.RatTrig
import io.github.svijaykoushik.exact.calccore.ratpack.RpNumber

/** `CalcEngine::RationalMath`: the functions of the engine on [Rational], at `RATIONAL_PRECISION`. */
internal open class RationalMath(ctx: RatContext) : RationalArithmetic(ctx) {
    fun frac(r: Rational) = Rational(RatArith.fracrat(ctx, r.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    fun integer(r: Rational) = Rational(RatArith.intrat(ctx, r.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    fun pow(base: Rational, pow: Rational) =
        Rational(RatExp.powrat(ctx, base.toRpRat(), pow.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    fun root(base: Rational, root: Rational) = pow(base, invert(root))

    fun fact(r: Rational) = Rational(RatFact.factrat(ctx, r.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    fun mod(a: Rational, b: Rational) = Rational(RatLogic.modrat(ctx, a.toRpRat(), b.toRpRat()))

    fun exp(r: Rational) = Rational(RatExp.exprat(ctx, r.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    fun log(r: Rational) = Rational(RatExp.lograt(ctx, r.toRpRat(), RATIONAL_PRECISION))

    /** `Log(rat) / Rational{ ln_ten }`. */
    fun log10(r: Rational) = log(r) / Rational(ctx.rat("ln_ten"))

    /** `1 / rat`. */
    fun invert(r: Rational) = Rational.of(1) / r

    fun abs(r: Rational) = Rational(RpNumber(1, r.p.exp, r.p.limbs()), RpNumber(1, r.q.exp, r.q.limbs()))

    fun sin(r: Rational, a: AngleType) = Rational(RatTrig.sinanglerat(ctx, r.toRpRat(), a, RATIONAL_BASE, RATIONAL_PRECISION))

    fun cos(r: Rational, a: AngleType) = Rational(RatTrig.cosanglerat(ctx, r.toRpRat(), a, RATIONAL_BASE, RATIONAL_PRECISION))

    fun tan(r: Rational, a: AngleType) = Rational(RatTrig.tananglerat(ctx, r.toRpRat(), a, RATIONAL_BASE, RATIONAL_PRECISION))

    fun asin(r: Rational, a: AngleType) = Rational(RatTrig.asinanglerat(ctx, r.toRpRat(), a, RATIONAL_BASE, RATIONAL_PRECISION))

    fun acos(r: Rational, a: AngleType) = Rational(RatTrig.acosanglerat(ctx, r.toRpRat(), a, RATIONAL_BASE, RATIONAL_PRECISION))

    fun atan(r: Rational, a: AngleType) = Rational(RatTrig.atananglerat(ctx, r.toRpRat(), a, RATIONAL_BASE, RATIONAL_PRECISION))

    fun sinh(r: Rational) = Rational(RatHyp.sinhrat(ctx, r.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    fun cosh(r: Rational) = Rational(RatHyp.coshrat(ctx, r.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    fun tanh(r: Rational) = Rational(RatHyp.tanhrat(ctx, r.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    fun asinh(r: Rational) = Rational(RatHyp.asinhrat(ctx, r.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    fun acosh(r: Rational) = Rational(RatHyp.acoshrat(ctx, r.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    fun atanh(r: Rational) = Rational(RatHyp.atanhrat(ctx, r.toRpRat(), RATIONAL_PRECISION))
}
