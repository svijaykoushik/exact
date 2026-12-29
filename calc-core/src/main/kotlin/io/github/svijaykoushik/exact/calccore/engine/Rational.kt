// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CEngine/Rational.cpp, src/CalcManager/Header Files/Rational.h

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.Conv
import io.github.svijaykoushik.exact.calccore.ratpack.NumberFormat
import io.github.svijaykoushik.exact.calccore.ratpack.RatArith
import io.github.svijaykoushik.exact.calccore.ratpack.RatContext
import io.github.svijaykoushik.exact.calccore.ratpack.RatLogic
import io.github.svijaykoushik.exact.calccore.ratpack.RatText
import io.github.svijaykoushik.exact.calccore.ratpack.RpNumber
import io.github.svijaykoushik.exact.calccore.ratpack.RpRat

internal const val RATIONAL_BASE: Long = 10

internal const val RATIONAL_PRECISION: Int = 128

/**
 * `CalcEngine::Rational`: an immutable numerator/denominator pair of numbers.
 *
 * Equality and ordering depend on the Ratpack precision and constants, so they are the functions
 * [RationalArithmetic.eq], `lt`, ... and `==` on a `Rational` is rejected rather than silently structural.
 */
internal class Rational(val p: RpNumber, val q: RpNumber) {
    constructor() : this(defaultNumber(), RpNumber(1, 0, intArrayOf(1)))

    constructor(prat: RpRat) : this(prat.pp, prat.pq)

    fun toRpRat(): RpRat = RpRat(p, q)

    operator fun unaryMinus(): Rational = Rational(RpNumber(-1 * p.sign, p.exp, p.limbs()), q)

    override fun equals(other: Any?): Boolean =
        throw UnsupportedOperationException("compare rationals with RationalArithmetic.eq, not ==")

    override fun hashCode(): Int = throw UnsupportedOperationException("Rational has no hash code")

    override fun toString(): String = "${p.sign}:${p.exp}:${p.limbs().joinToString(",") { Integer.toHexString(it) }}|" +
        "${q.sign}:${q.exp}:${q.limbs().joinToString(",") { Integer.toHexString(it) }}"

    companion object {
        /** `Rational(Number const&)`. */
        fun fromNumber(n: RpNumber): Rational {
            var qExp = 0
            if (n.exp < 0) qExp -= n.exp
            return Rational(RpNumber(n.sign, 0, n.limbs()), RpNumber(1, qExp, intArrayOf(1)))
        }

        /** `Rational(int32_t)`. */
        fun of(i: Int): Rational = Rational(Conv.i32torat(i))

        /** `Rational(uint32_t)`; [ui] carries the unsigned value as its bit pattern. */
        fun ofUnsigned(ui: Int): Rational = Rational(Conv.Ui32torat(ui))
    }
}

/**
 * The operators of `CalcEngine::Rational`, which upstream implements with the process-global Ratpack
 * constants. Here they are members of a class holding the [RatContext], so an engine that extends it
 * writes `a + b`, `a shl b` and `lt(a, b)` as the C++ does, at `RATIONAL_PRECISION` and `RATIONAL_BASE`.
 */
internal open class RationalArithmetic(val ctx: RatContext) {
    operator fun Rational.plus(rhs: Rational): Rational =
        Rational(RatArith.addrat(ctx, toRpRat(), rhs.toRpRat(), RATIONAL_PRECISION))

    operator fun Rational.minus(rhs: Rational): Rational =
        Rational(RatArith.subrat(ctx, toRpRat(), rhs.toRpRat(), RATIONAL_PRECISION))

    operator fun Rational.times(rhs: Rational): Rational =
        Rational(RatArith.mulrat(ctx, toRpRat(), rhs.toRpRat(), RATIONAL_PRECISION))

    operator fun Rational.div(rhs: Rational): Rational =
        Rational(RatArith.divrat(ctx, toRpRat(), rhs.toRpRat(), RATIONAL_PRECISION))

    operator fun Rational.rem(rhs: Rational): Rational = Rational(RatArith.remrat(ctx, toRpRat(), rhs.toRpRat()))

    infix fun Rational.shl(rhs: Rational): Rational =
        Rational(RatLogic.lshrat(ctx, toRpRat(), rhs.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    infix fun Rational.shr(rhs: Rational): Rational =
        Rational(RatLogic.rshrat(ctx, toRpRat(), rhs.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    infix fun Rational.and(rhs: Rational): Rational =
        Rational(RatLogic.andrat(ctx, toRpRat(), rhs.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    infix fun Rational.or(rhs: Rational): Rational =
        Rational(RatLogic.orrat(ctx, toRpRat(), rhs.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    infix fun Rational.xor(rhs: Rational): Rational =
        Rational(RatLogic.xorrat(ctx, toRpRat(), rhs.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION))

    /** `operator==`. */
    fun eq(lhs: Rational, rhs: Rational): Boolean = RatArith.rat_equ(ctx, lhs.toRpRat(), rhs.toRpRat(), RATIONAL_PRECISION)

    /** `operator!=`. */
    fun ne(lhs: Rational, rhs: Rational): Boolean = !eq(lhs, rhs)

    /** `operator<`. */
    fun lt(lhs: Rational, rhs: Rational): Boolean = RatArith.rat_lt(ctx, lhs.toRpRat(), rhs.toRpRat(), RATIONAL_PRECISION)

    /** `operator>`, defined upstream as `rhs < lhs`. */
    fun gt(lhs: Rational, rhs: Rational): Boolean = lt(rhs, lhs)

    /** `operator<=`, defined upstream as `!(lhs > rhs)`. */
    fun le(lhs: Rational, rhs: Rational): Boolean = !gt(lhs, rhs)

    /** `operator>=`, defined upstream as `!(lhs < rhs)`. */
    fun ge(lhs: Rational, rhs: Rational): Boolean = !lt(lhs, rhs)

    /** `Rational::ToString`. */
    fun toString(r: Rational, radix: Int, format: NumberFormat, precision: Int): String =
        RatText.ratToString(ctx, r.toRpRat(), format, radix.toLong(), precision)

    /** `Rational::ToUInt64_t`; the unsigned value as its bit pattern. */
    fun toUInt64(r: Rational): Long = RatLogic.rattoUi64(ctx, r.toRpRat(), RATIONAL_BASE, RATIONAL_PRECISION)

    /** `Rational(uint64_t)`: `(Rational{hi} << 32) | lo`. */
    fun ofUnsigned64(ui: Long): Rational {
        val hi = ((ui ushr 32) and 0xffffffffL).toInt()
        val lo = ui.toInt()
        return (Rational.ofUnsigned(hi) shl Rational.of(32)) or Rational.ofUnsigned(lo)
    }
}
