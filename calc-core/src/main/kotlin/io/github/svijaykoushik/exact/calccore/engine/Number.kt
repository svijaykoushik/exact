// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CEngine/Number.cpp, src/CalcManager/Header Files/Number.h

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.RpNumber

/*
 * Upstream `CalcEngine::Number` is an immutable (sign, exponent, mantissa) triple that converts to and from
 * the Ratpack `NUMBER`. The Kotlin Ratpack port already represents numbers as the immutable `RpNumber`
 * with the same three parts, so `RpNumber` is the engine's `Number`; the two members of the upstream class
 * that are not plain accessors are provided here.
 */

/** `Number::Number()`: sign +1, exponent 0, mantissa `{0}`. */
internal fun defaultNumber(): RpNumber = RpNumber(1, 0, intArrayOf(0))

/** `Number::Number(sign, exp, mantissa)`. */
internal fun numberOf(sign: Int, exp: Int, mantissa: IntArray): RpNumber = RpNumber(sign, exp, mantissa)

/** `Number::IsZero`: every limb of the mantissa is zero. */
internal fun RpNumber.isZeroNumber(): Boolean {
    for (i in 0 until cdigit) if (limb(i) != 0L) return false
    return true
}
