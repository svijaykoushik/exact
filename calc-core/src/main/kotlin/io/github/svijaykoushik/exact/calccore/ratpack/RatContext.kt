// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/support.cpp, src/CalcManager/Ratpack/ratpak.h

package io.github.svijaykoushik.exact.calccore.ratpack

import kotlin.math.ceil
import kotlin.math.ln

/**
 * All state that Ratpack keeps in file-level globals, owned by one engine.
 *
 * Constants are stored under their upstream variable names (`num_one`, `rat_smallest`, `pi`, ...).
 * Before the first [configure] every constant is absent, as in the Microsoft engine.
 */
internal class RatContext {
    /** `g_ratio`: how many limbs of the internal radix one digit of the working radix needs, less one. */
    var ratio: Int = 0
        private set

    /** `g_ftrueinfinite` */
    var trueInfinite: Boolean = false

    /** `cbitsofprecision`: 9 * 10 * 32, the precision of the precomputed table. */
    var bitsOfPrecision: Int = RATIO_FOR_DECIMAL * DECIMAL * CALC_DECIMAL_DIGITS_DEFAULT
        private set

    /** `g_decimalSeparator` */
    var decimalSeparator: Char = '.'

    private val nums = HashMap<String, RpNumber>()
    private val rats = HashMap<String, RpRat>()

    fun numOrNull(name: String): RpNumber? = nums[name]
    fun ratOrNull(name: String): RpRat? = rats[name]
    fun num(name: String): RpNumber = nums[name] ?: throw IllegalStateException("constant $name is not set")
    fun rat(name: String): RpRat = rats[name] ?: throw IllegalStateException("constant $name is not set")

    /** Names of the constants currently held, sorted. */
    fun constantNames(): List<String> = (nums.keys + rats.keys).sorted()

    /**
     * `ChangeConstants(radix, precision)`.
     *
     * Always sets `g_ratio` and `rat_nRadix`. If the precomputed table is too coarse for the request
     * (`cbitsofprecision < g_ratio * radix * precision`, in `Int` arithmetic) the growth branch derives constants
     * and raises `cbitsofprecision`; otherwise the table branch reloads the table and recomputes only
     * `rat_smallest` and `rat_negsmallest`. As upstream, the growth branch never sets `rat_byte`.
     */
    fun configure(radix: Int, precision: Int) {
        ratio = ratioFor(radix)
        rats["rat_nRadix"] = Conv.i32torat(radix)
        if (bitsOfPrecision < ratio * radix * precision) {
            trueInfinite = false
            for ((name, v) in listOf("num_one" to 1, "num_two" to 2, "num_five" to 5, "num_six" to 6, "num_ten" to 10)) {
                if (nums[name] == null) nums[name] = Num.i32tonum(v, BASEX)
            }
            for ((name, v) in listOf(
                "rat_six" to 6, "rat_two" to 2, "rat_zero" to 0, "rat_one" to 1, "rat_neg_one" to -1, "rat_ten" to 10,
                "rat_word" to 0xffff, "rat_400" to 400, "rat_360" to 360, "rat_200" to 200, "rat_180" to 180,
                "rat_max_exp" to 100000, "rat_max_fact" to 3249, "rat_min_fact" to -1000,
            )) {
                if (rats[name] == null) rats[name] = Conv.i32torat(v)
            }
            val smallest = RatArith.ratpowi32(this, rat("rat_nRadix"), -precision, precision)
            rats["rat_smallest"] = smallest
            rats["rat_negsmallest"] = RpRat(smallest.pp.copy(sign = -1), smallest.pq)
            if (rats["rat_half"] == null) rats["rat_half"] = RpRat(num("num_one"), num("num_two"))
            if (rats["pt_eight_five"] == null) rats["pt_eight_five"] = RpRat(Num.i32tonum(85, BASEX), Num.i32tonum(100, BASEX))
            val two = rat("rat_two")
            val one = rat("rat_one")
            rats["rat_qword"] = RatArith._subrat(this, RpRat(Num.numpowi32(this, two.pp, 64, BASEX, precision), two.pq), one, precision)
            rats["rat_dword"] = RatArith._subrat(this, RpRat(Num.numpowi32(this, two.pp, 32, BASEX, precision), two.pq), one, precision)
            val twoTo31 = RpRat(Num.numpowi32(this, two.pp, 31, BASEX, precision), two.pq)
            rats["rat_max_i32"] = RatArith._subrat(this, twoTo31, one, precision)
            rats["rat_min_i32"] = twoTo31.let { RpRat(it.pp.copy(sign = it.pp.sign * -1), it.pq) }
            val maxExp = rat("rat_max_exp")
            rats["rat_min_exp"] = RpRat(maxExp.pp.copy(sign = maxExp.pp.sign * -1), maxExp.pq)
            bitsOfPrecision = ratio * radix * precision
            computeTranscendentals(radix.toLong(), precision + ratio)
        } else {
            loadPrecomputedConstants()
            val smallest = RatArith.ratpowi32(this, rat("rat_nRadix"), -precision, precision)
            rats["rat_smallest"] = smallest
            rats["rat_negsmallest"] = RpRat(smallest.pp.copy(sign = -1), smallest.pq)
        }
    }

    /** The transcendental constants of the growth branch, in the order and at the precision `ChangeConstants` uses. */
    private fun computeTranscendentals(radix: Long, extraPrecision: Int) {
        val pi = RatArith.mulrat(this, RatTrig.asinrat(this, rat("rat_half"), radix, extraPrecision), rat("rat_six"), extraPrecision)
        rats["pi"] = pi
        rats["two_pi"] = RatArith._addrat(this, pi, pi, extraPrecision)
        val piOverTwo = RatArith.divrat(this, pi, rat("rat_two"), extraPrecision)
        rats["pi_over_two"] = piOverTwo
        rats["one_pt_five_pi"] = RatArith._addrat(this, pi, piOverTwo, extraPrecision)
        rats["e_to_one_half"] = RatExp._exprat(this, rat("rat_half"), extraPrecision)
        rats["rat_exp"] = RatExp._exprat(this, rat("rat_one"), extraPrecision)
        rats["ln_ten"] = RatExp._lograt(this, rat("rat_ten"), extraPrecision)
        rats["ln_two"] = RatExp._lograt(this, rat("rat_two"), extraPrecision)
        rats["rad_to_deg"] = RatArith.divrat(this, Conv.i32torat(180), pi, extraPrecision)
        rats["rad_to_grad"] = RatArith.divrat(this, Conv.i32torat(200), pi, extraPrecision)
    }

    /** `_readconstants`: replace every constant by its value in the precomputed table (radix 10, precision 32). */
    internal fun loadPrecomputedConstants() {
        nums.putAll(RatConstTable.numbers)
        rats.putAll(RatConstTable.rationals)
    }

    /** True if `ChangeConstants` for these arguments takes the growth branch. */
    fun needsGrowth(radix: Int, precision: Int): Boolean = bitsOfPrecision < ratioFor(radix) * radix * precision

    companion object {
        const val RATIO_FOR_DECIMAL = 9
        const val DECIMAL = 10
        const val CALC_DECIMAL_DIGITS_DEFAULT = 32

        /** `ceil(BASEXPWR / log2(radix)) - 1`, with exact log2 for powers of two. */
        fun ratioFor(radix: Int): Int {
            require(radix >= 2) { "radix must be at least 2" }
            val log2 = if (radix and (radix - 1) == 0) Integer.numberOfTrailingZeros(radix).toDouble() else ln(radix.toDouble()) / ln(2.0)
            return ceil(BASEXPWR / log2).toInt() - 1
        }
    }
}
