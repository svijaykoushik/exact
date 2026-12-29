// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/ratpak.h

package io.github.svijaykoushik.exact.calccore.ratpack

/**
 * The state the `CREATETAYLOR` family of macros keeps in local variables (`xx`, `n2`, `pret`, `thisterm`) and the
 * macros that update it. The order in which a function applies them decides where truncation happens, so each series
 * calls them in the order of the Microsoft source.
 */
internal class Taylor(private val ctx: RatContext, private val px: RpRat, private val precision: Int) {
    /** `xx`: the argument squared. */
    var xx: RpRat = RatArith.mulrat(ctx, px, px, precision)

    /** `n2`: the term counter, in the internal radix. */
    var n2: RpNumber = Num.i32tonum(0, BASEX)

    /** `pret`: the running sum. */
    var pret: RpRat = RpRat(Num.i32tonum(0, BASEX), Num.i32tonum(0, BASEX))

    /** `thisterm`: the current term. */
    lateinit var thisterm: RpRat

    /** `INC(n2)` */
    fun inc() {
        n2 = incNum(ctx, n2)
    }

    /** `DEC(n2)`: not used by any function ported here. */

    /** `MULNUM(n2)` */
    fun mulNum() {
        thisterm = RpRat(Num.mulnumx(thisterm.pp, n2), thisterm.pq)
    }

    /** `DIVNUM(n2)` */
    fun divNum() {
        thisterm = RpRat(thisterm.pp, Num.mulnumx(thisterm.pq, n2))
    }

    /** `NEXTTERM(p, d, precision)`: multiply the term by [p], apply [d], add the term to the sum. */
    fun nextTerm(p: RpRat, d: () -> Unit) {
        thisterm = RatArith.mulrat(ctx, thisterm, p, precision)
        d()
        pret = RatArith._addrat(ctx, pret, thisterm, precision)
    }

    /** `SMALL_ENOUGH_RAT(thisterm, precision)` */
    fun smallEnough(): Boolean = RatArith.smallEnough(ctx, thisterm, precision)

    /** `DESTROYTAYLOR`'s result: the trimmed sum. */
    fun result(): RpRat = RatArith.trimit(ctx, pret, precision)
}

/** `INC(a)` for a number in the internal radix. */
internal fun incNum(ctx: RatContext, a: RpNumber): RpNumber =
    if (a.limb(0) < BASEX - 1) {
        val m = a.limbs()
        m[0] = m[0] + 1
        RpNumber(a.sign, a.exp, m)
    } else {
        Num.addnum(a, ctx.num("num_one"), BASEX)
    }
