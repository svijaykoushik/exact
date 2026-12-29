// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/Ratpack/num.cpp, src/CalcManager/Ratpack/basex.cpp, src/CalcManager/Ratpack/conv.cpp

package io.github.svijaykoushik.exact.calccore.ratpack

/**
 * Mutable working copy of a Ratpack `NUMBER`, used inside the algorithms the way upstream uses
 * `PNUMBER`: [mant] has room for more limbs than [cdigit] (upstream allocates `size + 1` zeroed limbs),
 * and limbs beyond [cdigit] read as whatever the array holds (zero unless a trim left stale data).
 */
internal class WorkNum(var sign: Int, var exp: Int, var cdigit: Int, val mant: IntArray) {
    /** `createnum(c, size)`: zeroed header, `size + 1` zeroed limbs. */
    constructor(size: Int) : this(0, 0, 0, IntArray(size + 1))

    fun freeze(): RpNumber = RpNumber(sign, exp, mant.copyOf(cdigit))

    /** `DUPNUM`: same header and limbs, with room for one more limb. */
    fun dup(): WorkNum {
        val m = IntArray(cdigit + 1)
        System.arraycopy(mant, 0, m, 0, cdigit) // upstream copies exactly cdigit limbs
        return WorkNum(sign, exp, cdigit, m)
    }
}

internal fun RpNumber.work(): WorkNum {
    val m = IntArray(cdigit + 1)
    val src = limbs()
    System.arraycopy(src, 0, m, 0, cdigit)
    return WorkNum(sign, exp, cdigit, m)
}

/** Unsigned 32-bit helpers: limbs are `uint32_t` upstream. */
private fun Int.u(): UInt = this.toUInt()

internal object Num {
    // ---- predicates (num.cpp) --------------------------------------------------------------

    fun zernum(a: RpNumber): Boolean {
        for (i in 0 until a.cdigit) if (a.limb(i) != 0L) return false
        return true
    }

    private fun zernum(a: WorkNum): Boolean {
        for (i in 0 until a.cdigit) if (a.mant[i] != 0) return false
        return true
    }

    fun equnum(a: RpNumber, b: RpNumber): Boolean = equnum(a.work(), b.work())

    private fun equnum(a: WorkNum, b: WorkNum): Boolean {
        val diff = (a.cdigit + a.exp) - (b.cdigit + b.exp)
        if (diff != 0) return false
        var pa = a.cdigit - 1
        var pb = b.cdigit - 1
        var cdigits = maxOf(a.cdigit, b.cdigit)
        val ccdigits = cdigits
        while (cdigits > 0) {
            val da = if (cdigits > ccdigits - a.cdigit) a.mant[pa--] else 0
            val db = if (cdigits > ccdigits - b.cdigit) b.mant[pb--] else 0
            if (da != db) return false
            cdigits--
        }
        return true
    }

    fun lessnum(a: RpNumber, b: RpNumber): Boolean = lessnum(a.work(), b.work())

    private fun lessnum(a: WorkNum, b: WorkNum): Boolean {
        var diff = (a.cdigit + a.exp) - (b.cdigit + b.exp)
        if (diff < 0) return true
        if (diff > 0) return false
        var pa = a.cdigit - 1
        var pb = b.cdigit - 1
        var cdigits = maxOf(a.cdigit, b.cdigit)
        val ccdigits = cdigits
        while (cdigits > 0) {
            val da = if (cdigits > ccdigits - a.cdigit) a.mant[pa--] else 0
            val db = if (cdigits > ccdigits - b.cdigit) b.mant[pb--] else 0
            diff = da - db // uint32 subtraction, read as int32 (upstream)
            if (diff != 0) return diff < 0
            cdigits--
        }
        return false
    }

    // ---- addition (num.cpp) ----------------------------------------------------------------

    fun addnum(a: RpNumber, b: RpNumber, radix: Long): RpNumber = addnum(a.work(), b.work(), radix).freeze()

    private fun addnum(a: WorkNum, b: WorkNum, radix: Long): WorkNum {
        if (b.cdigit > 1 || b.mant[0] != 0) {
            return if (a.cdigit > 1 || a.mant[0] != 0) _addnum(a, b, radix) else b.dup()
        }
        return a
    }

    private fun _addnum(a: WorkNum, b: WorkNum, radix: Long): WorkNum {
        val r = radix.toUInt()
        var cdigits = maxOf(a.cdigit + a.exp, b.cdigit + b.exp) - minOf(a.exp, b.exp)
        val c = WorkNum(cdigits + 1)
        c.exp = minOf(a.exp, b.exp)
        var mexp = c.exp
        c.cdigit = cdigits
        var pcha = 0
        var pchb = 0
        var pchc = 0
        var cy = 0u
        var fcompla = false
        var fcomplb = false
        if (a.sign != b.sign) {
            cy = 1u
            fcompla = a.sign == -1
            fcomplb = b.sign == -1
        }
        while (cdigits > 0) {
            var da = if (mexp >= a.exp && cdigits + a.exp - c.exp > c.cdigit - a.cdigit) a.mant[pcha++].u() else 0u
            var db = if (mexp >= b.exp && cdigits + b.exp - c.exp > c.cdigit - b.cdigit) b.mant[pchb++].u() else 0u
            if (fcompla) da = r - 1u - da
            if (fcomplb) db = r - 1u - db
            cy = da + db + cy
            c.mant[pchc++] = (cy % r).toInt()
            cy /= r
            cdigits--
            mexp++
        }
        if (cy != 0u && !(fcompla || fcomplb)) {
            c.mant[pchc++] = cy.toInt()
            c.cdigit++
        }
        if (!(fcompla || fcomplb)) {
            c.sign = a.sign
        } else if (cy != 0u) {
            c.sign = 1
        } else {
            c.sign = -1
            cy = 1u
            cdigits = c.cdigit
            pchc = 0
            while (cdigits > 0) {
                cy = r - 1u - c.mant[pchc].u() + cy
                c.mant[pchc++] = (cy % r).toInt()
                cy /= r
                cdigits--
            }
        }
        while (c.cdigit > 1 && c.mant[--pchc] == 0) c.cdigit--
        return c
    }

    // ---- multiplication (num.cpp) ----------------------------------------------------------

    fun mulnum(a: RpNumber, b: RpNumber, radix: Long): RpNumber = mulnum(a.work(), b.work(), radix).freeze()

    private fun mulnum(a: WorkNum, b: WorkNum, radix: Long): WorkNum {
        if (b.cdigit > 1 || b.mant[0] != 1 || b.exp != 0) {
            if (a.cdigit > 1 || a.mant[0] != 1 || a.exp != 0) return _mulnum(a, b, radix)
            val sign = a.sign
            val d = b.dup()
            d.sign *= sign
            return d
        }
        val d = a.dup()
        d.sign *= b.sign
        return d
    }

    private fun _mulnum(a: WorkNum, b: WorkNum, radix: Long): WorkNum {
        val r = radix.toULong()
        var ibdigit = a.cdigit + b.cdigit - 1
        val c = WorkNum(ibdigit + 1)
        c.cdigit = ibdigit
        c.sign = a.sign * b.sign
        c.exp = a.exp + b.exp
        var pcha = 0
        var pchcoffset = 0
        var iadigit = a.cdigit
        var icdigit = 0
        while (iadigit > 0) {
            val da = a.mant[pcha++].u()
            var pchb = 0
            var pchc = pchcoffset++
            ibdigit = b.cdigit
            while (ibdigit > 0) {
                var cy = 0uL
                var mcy = da.toULong() * b.mant[pchb].u().toULong()
                if (mcy != 0uL) {
                    icdigit = 0
                    if (ibdigit == 1 && iadigit == 1) c.cdigit++
                }
                while (mcy != 0uL || cy != 0uL) {
                    cy += c.mant[pchc + icdigit].u().toULong() + (mcy % r)
                    c.mant[pchc + icdigit++] = (cy % r).toUInt().toInt()
                    mcy /= r
                    cy /= r
                }
                pchb++
                pchc++
                ibdigit--
            }
            iadigit--
        }
        while (c.cdigit > 1 && c.mant[c.cdigit - 1] == 0) c.cdigit--
        return c
    }

    // ---- remainder (num.cpp) ---------------------------------------------------------------

    /** `remnum`. A zero divisor never terminates upstream; here it raises INVALIDRANGE (see spec). */
    fun remnum(a: RpNumber, b: RpNumber, radix: Long): RpNumber {
        if (zernum(b)) throw CalcException(CalcError.INVALIDRANGE)
        return remnum(a.work(), b.work(), radix).freeze()
    }

    private fun remnum(a0: WorkNum, b: WorkNum, radix: Long): WorkNum {
        var a = a0
        while (!lessnum(a, b)) {
            var tmp = b.dup()
            if (lessnum(tmp, a)) {
                tmp.exp = a.cdigit + a.exp - tmp.cdigit
                if (msd(a) <= msd(tmp)) tmp.exp--
            }
            var lasttmp: WorkNum? = i32tonumWork(0, radix)
            while (lessnum(tmp, a)) {
                lasttmp = tmp.dup()
                tmp = addnum(tmp, tmp, radix)
            }
            if (lessnum(a, tmp)) {
                tmp = lasttmp!!
            }
            tmp.sign = -1 * a.sign
            a = addnum(a, tmp, radix)
        }
        return a
    }

    /** `MSD(x)`: the most significant limb, compared unsigned upstream (`MANTTYPE`). */
    private fun msd(x: WorkNum): UInt = x.mant[x.cdigit - 1].u()

    // ---- division (num.cpp) ----------------------------------------------------------------

    fun divnum(a: RpNumber, b: RpNumber, radix: Long, precision: Int): RpNumber {
        val aw = a.work()
        val bw = b.work()
        if (bw.cdigit > 1 || bw.mant[0] != 1 || bw.exp != 0) return _divnum(aw, bw, radix, precision).freeze()
        aw.sign *= bw.sign
        return aw.freeze()
    }

    private fun _divnum(a: WorkNum, b: WorkNum, radix: Long, precision: Int): WorkNum {
        require(radix in 2..65536) { "divnum builds a table of radix multiples; radix $radix is outside the supported range" }
        var thismax = precision + 2
        if (thismax < a.cdigit) thismax = a.cdigit
        if (thismax < b.cdigit) thismax = b.cdigit
        val c = WorkNum(thismax + 1)
        c.exp = (a.cdigit + a.exp) - (b.cdigit + b.exp) + 1
        c.sign = a.sign * b.sign
        var ptrc = thismax
        var rem = a.dup()
        val tmp = b.dup()
        tmp.sign = a.sign
        rem.exp = b.cdigit + b.exp - rem.cdigit
        // numberList: front = (radix-1)*b ... back = 0
        val numberList = ArrayList<WorkNum>(radix.toInt())
        numberList.add(i32tonumWork(0, radix))
        for (i in 1 until radix.toInt()) {
            numberList.add(addnum(numberList.last().dup(), tmp, radix))
        }
        numberList.reverse()
        var cdigits = 0
        while (cdigits++ < thismax && !zernum(rem)) {
            var digit = (radix - 1).toInt()
            var multiple: WorkNum? = null
            for (num in numberList) {
                if (!lessnum(rem, num) || --digit == 0) {
                    multiple = num
                    break
                }
            }
            if (digit != 0) {
                multiple!!.sign *= -1
                rem = addnum(rem, multiple, radix)
                multiple.sign *= -1
            }
            rem.exp++
            c.mant[ptrc--] = digit
        }
        cdigits--
        if (0 != ++ptrc) System.arraycopy(c.mant, ptrc, c.mant, 0, cdigits)
        if (cdigits == 0) {
            c.cdigit = 1
            c.exp = 0
        } else {
            c.cdigit = cdigits
            c.exp -= cdigits
            while (c.cdigit > 1 && c.mant[c.cdigit - 1] == 0) c.cdigit--
        }
        return c
    }

    // ---- internal radix (basex.cpp) --------------------------------------------------------

    fun mulnumx(a: RpNumber, b: RpNumber): RpNumber = mulnumx(a.work(), b.work()).freeze()

    private fun mulnumx(a: WorkNum, b: WorkNum): WorkNum {
        if (b.cdigit > 1 || b.mant[0] != 1 || b.exp != 0) {
            if (a.cdigit > 1 || a.mant[0] != 1 || a.exp != 0) return _mulnumx(a, b)
            val sign = a.sign
            val d = b.dup()
            d.sign *= sign
            return d
        }
        val d = a.dup()
        d.sign *= b.sign
        return d
    }

    private fun _mulnumx(a: WorkNum, b: WorkNum): WorkNum {
        var ibdigit = a.cdigit + b.cdigit - 1
        val c = WorkNum(ibdigit + 1)
        c.cdigit = ibdigit
        c.sign = a.sign * b.sign
        c.exp = a.exp + b.exp
        var ptra = 0
        var ptrcoffset = 0
        var iadigit = a.cdigit
        var icdigit = 0
        val mask = 0x7FFFFFFFu // (uint32_t)~BASEX
        while (iadigit > 0) {
            val da = a.mant[ptra++].u()
            var ptrb = 0
            var ptrc = ptrcoffset++
            ibdigit = b.cdigit
            while (ibdigit > 0) {
                var cy = 0uL
                var mcy = da.toULong() * b.mant[ptrb].u().toULong()
                if (mcy != 0uL) {
                    icdigit = 0
                    if (ibdigit == 1 && iadigit == 1) c.cdigit++
                }
                while (mcy != 0uL || cy != 0uL) {
                    cy += c.mant[ptrc + icdigit].u().toULong() + (mcy.toUInt() and mask).toULong()
                    c.mant[ptrc + icdigit++] = (cy.toUInt() and mask).toInt()
                    mcy = mcy shr BASEXPWR
                    cy = cy shr BASEXPWR
                }
                ptrb++
                ptrc++
                ibdigit--
            }
            iadigit--
        }
        while (c.cdigit > 1 && c.mant[c.cdigit - 1] == 0) c.cdigit--
        return c
    }

    fun numpowi32x(root: RpNumber, power: Int): RpNumber {
        var lret = i32tonumWork(1, BASEX)
        var r = root.work()
        var p = power
        while (p > 0) {
            if (p and 1 != 0) lret = mulnumx(lret, r)
            r = mulnumx(r, r)
            p = p shr 1
        }
        return lret.freeze()
    }

    fun divnumx(ctx: RatContext, a: RpNumber, b: RpNumber, precision: Int): RpNumber {
        val aw = a.work()
        val bw = b.work()
        if (bw.cdigit > 1 || bw.mant[0] != 1 || bw.exp != 0) {
            if (aw.cdigit > 1 || aw.mant[0] != 1 || aw.exp != 0) return _divnumx(ctx, aw, bw, precision).freeze()
            val sign = aw.sign
            val d = bw.dup()
            d.sign *= sign
            return d.freeze()
        }
        aw.sign *= bw.sign
        return aw.freeze()
    }

    private fun _divnumx(ctx: RatContext, a: WorkNum, b: WorkNum, precision: Int): WorkNum {
        var thismax = precision + ctx.ratio
        if (thismax < a.cdigit) thismax = a.cdigit
        if (thismax < b.cdigit) thismax = b.cdigit
        val c = WorkNum(thismax + 1)
        c.exp = (a.cdigit + a.exp) - (b.cdigit + b.exp) + 1
        c.sign = a.sign * b.sign
        var ptrc = thismax
        var cdigits = 0
        var rem = a.dup()
        rem.sign = b.sign
        rem.exp = b.cdigit + b.exp - rem.cdigit
        while (cdigits++ < thismax && !zernum(rem)) {
            var digit = 0
            c.mant[ptrc] = 0
            while (!lessnum(rem, b)) {
                digit = 1
                var tmp = b.dup()
                var lasttmp: WorkNum? = i32tonumWork(0, BASEX)
                while (lessnum(tmp, rem)) {
                    lasttmp = tmp.dup()
                    tmp = addnum(tmp, tmp, BASEX)
                    digit *= 2
                }
                if (lessnum(rem, tmp)) {
                    digit /= 2
                    tmp = lasttmp!!
                }
                tmp.sign *= -1
                rem = addnum(rem, tmp, BASEX)
                c.mant[ptrc] = c.mant[ptrc] or digit
            }
            rem.exp++
            ptrc--
        }
        cdigits--
        if (0 != ++ptrc) System.arraycopy(c.mant, ptrc, c.mant, 0, cdigits)
        if (cdigits == 0) {
            c.exp = 0
            c.cdigit = 1
        } else {
            c.cdigit = cdigits
            c.exp -= cdigits
            while (c.cdigit > 1 && c.mant[c.cdigit - 1] == 0) c.cdigit--
        }
        return c
    }

    // ---- conversions needed by the algorithms (conv.cpp) -----------------------------------

    fun i32tonum(value: Int, radix: Long): RpNumber = i32tonumWork(value, radix).freeze()

    internal fun i32tonumWork(value: Int, radix: Long): WorkNum {
        val n = WorkNum(MAX_LONG_SIZE)
        var ini32 = value
        n.cdigit = 0
        n.exp = 0
        if (ini32 < 0) {
            n.sign = -1
            ini32 *= -1
        } else {
            n.sign = 1
        }
        var p = 0
        do {
            val u = ini32.toLong() and 0xFFFFFFFFL // `ini32 % radix` converts to uint32_t
            n.mant[p++] = (u % radix).toInt()
            ini32 = (u / radix).toInt()
            n.cdigit++
        } while (ini32 != 0)
        return n
    }

    fun Ui32tonum(value: Int, radix: Long): RpNumber {
        val n = WorkNum(MAX_LONG_SIZE)
        var u = value.toLong() and 0xFFFFFFFFL
        n.cdigit = 0
        n.exp = 0
        n.sign = 1
        var p = 0
        do {
            n.mant[p++] = (u % radix).toInt()
            u /= radix
            n.cdigit++
        } while (u != 0L)
        return n.freeze()
    }

    const val MAX_LONG_SIZE = 33

    fun numpowi32(ctx: RatContext, root: RpNumber, power: Int, radix: Long, precision: Int): RpNumber {
        var lret = i32tonumWork(1, radix)
        var r = root.work()
        var p = power
        while (p > 0) {
            if (p and 1 != 0) lret = mulnum(lret, r, radix)
            r = mulnum(r, r, radix)
            trimnum(ctx, r, precision)
            p = p shr 1
        }
        return lret.freeze()
    }

    /** `TRIMNUM(x, precision)` */
    private fun trimnum(ctx: RatContext, x: WorkNum, precision: Int) {
        if (!ctx.trueInfinite) {
            val trim = x.cdigit - precision - ctx.ratio
            if (trim > 1) {
                System.arraycopy(x.mant, trim, x.mant, 0, x.cdigit - trim)
                x.cdigit -= trim
                x.exp += trim
            }
        }
    }

    fun gcd(a: RpNumber, b: RpNumber): RpNumber {
        if (zernum(a)) return b
        if (zernum(b)) return a
        var larger: WorkNum
        var smaller: WorkNum
        if (lessnum(a, b)) {
            larger = b.work()
            smaller = a.work()
        } else {
            larger = a.work()
            smaller = b.work()
        }
        while (!zernum(smaller)) {
            larger = remnum(larger, smaller, BASEX)
            val r = larger
            larger = smaller
            smaller = r
        }
        return larger.freeze()
    }
}
