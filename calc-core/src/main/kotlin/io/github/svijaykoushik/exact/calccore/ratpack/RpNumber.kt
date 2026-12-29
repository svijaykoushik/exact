// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/ratpak.h

package io.github.svijaykoushik.exact.calccore.ratpack

/** Internal radix of Ratpack, 2^31 (`BASEX`), as a Long because it does not fit a signed Int. */
internal const val BASEX: Long = 0x80000000L

/** `BASEXPWR`: log2(BASEX). */
internal const val BASEXPWR: Int = 31

/**
 * Ratpack `NUMBER`: sign (+1 or -1), exponent, and [cdigit] limbs, least significant first.
 *
 * Limbs are unsigned 32-bit values stored as Int bit patterns (upstream's division can produce limbs
 * with the top bit set). Instances are immutable: the array is never modified after construction.
 */
internal class RpNumber(val sign: Int, val exp: Int, private val mant: IntArray) {
    val cdigit: Int get() = mant.size

    /** The limb at [index] as an unsigned value. */
    fun limb(index: Int): Long = mant[index].toLong() and 0xFFFFFFFFL

    fun limbs(): IntArray = mant.copyOf()

    fun copy(sign: Int = this.sign, exp: Int = this.exp): RpNumber = RpNumber(sign, exp, mant)

    override fun equals(other: Any?): Boolean =
        other is RpNumber && sign == other.sign && exp == other.exp && mant.contentEquals(other.mant)

    override fun hashCode(): Int = (sign * 31 + exp) * 31 + mant.contentHashCode()

    /** Same text form as the oracle: `+:0:1,2` (sign, exponent, hex limbs least significant first). */
    override fun toString(): String =
        (if (sign < 0) "-" else "+") + ":" + exp + ":" + mant.joinToString(",") { Integer.toHexString(it) }
}

/** Ratpack `RAT`: numerator over denominator, not reduced unless an operation reduces it. */
internal class RpRat(val pp: RpNumber, val pq: RpNumber) {
    override fun equals(other: Any?): Boolean = other is RpRat && pp == other.pp && pq == other.pq

    override fun hashCode(): Int = pp.hashCode() * 31 + pq.hashCode()

    override fun toString(): String = "$pp|$pq"
}
