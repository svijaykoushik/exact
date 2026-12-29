package io.github.svijaykoushik.exact.calccore.ratpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** The scenarios of the `ratpack-arithmetic` spec, stated directly (the vector replays cover them at scale). */
class RatpackScenariosTest {
    private fun ctx(radix: Int, precision: Int) = RatContext().also { it.configure(radix, precision) }
    private fun rat(p: Int, q: Int) = RpRat(Num.i32tonum(p, BASEX), Num.i32tonum(q, BASEX))
    private fun limb0(n: RpNumber) = n.limb(0).toInt()

    @Test
    fun unreducedResult() {
        val c = ctx(10, 32)
        val r = RatArith.mulrat(c, rat(2, 4), rat(3, 6), 32)
        assertEquals(6, limb0(r.pp))
        assertEquals(24, limb0(r.pq))
    }

    @Test
    fun exactRationalSum() {
        val c = ctx(10, 128)
        val r = RatArith.addrat(c, rat(1, 3), rat(1, 6), 128)
        // 1/3 + 1/6 = 9/18 as an unreduced fraction, equal to 1/2 exactly
        assertTrue(RatArith.rat_equ(c, r, rat(1, 2), 128))
        assertEquals(1, r.pp.cdigit)
    }

    @Test
    fun cancellationSnapsToZero() {
        val c = ctx(10, 32)
        val n = 1L shl 31
        // (n^5 - 1)/n^5 - 1 = -1/n^5, far below 10^-32 of the operands
        val big = Num.numpowi32x(Num.i32tonum(Int.MAX_VALUE, BASEX).let { Num.addnum(it, Num.i32tonum(1, BASEX), BASEX) }, 5)
        val a = RpRat(Num.addnum(big, Num.i32tonum(-1, BASEX), BASEX), big)
        val r = RatArith.addrat(c, a, rat(-1, 1), 32)
        assertTrue(Num.zernum(r.pp))
        assertEquals(n, 1L shl 31)
    }

    @Test
    fun errorsCarryTheMicrosoftCodes() {
        val c = ctx(10, 32)
        try {
            RatArith.divrat(c, rat(1, 1), rat(0, 1), 32)
            fail()
        } catch (e: CalcException) {
            assertEquals(CalcError.DIVIDEBYZERO, e.code)
        }
        try {
            RatArith.divrat(c, rat(0, 1), rat(0, 1), 32)
            fail()
        } catch (e: CalcException) {
            assertEquals(CalcError.INDEFINITE, e.code)
        }
    }

    @Test
    fun integerLimitRaisesDomainError() {
        val c = ctx(10, 32)
        val tooBig = RpRat(Num.mulnumx(Num.i32tonum(Int.MAX_VALUE, BASEX), Num.i32tonum(4, BASEX)), Num.i32tonum(1, BASEX))
        try {
            RatArith.rattoUi32(c, tooBig, 10, 32)
            fail()
        } catch (e: CalcException) {
            assertEquals(CalcError.DOMAIN, e.code)
        }
    }

    @Test
    fun radixRoundTrip() {
        val c = ctx(16, 32)
        val n = RawCodec.number("+:0:f,a,3,c")
        val internal = Conv.numtonRadixx(n, 16)
        assertEquals(n, Conv.nRadixxtonum(c, internal, 16, 32))
    }

    @Test
    fun floatFormatAtPrecisionSixteen() {
        val c = ctx(10, 16)
        assertEquals("0.3333333333333333", RatText.ratToString(c, rat(1, 3), NumberFormat.Float, 10, 16))
    }

    @Test
    fun scientificAndEngineeringLayout() {
        val c = ctx(10, 32)
        assertEquals("1.23456789e+8", RatText.ratToString(c, rat(123456789, 1), NumberFormat.Scientific, 10, 32))
        for (v in listOf(1234, 12345, 123456, 1234567)) {
            val text = RatText.ratToString(c, rat(v, 1), NumberFormat.Engineering, 10, 32)
            val exp = text.substringAfter('e').toInt()
            assertEquals("exponent of $text", 0, exp % 3)
        }
    }

    @Test
    fun enginesDoNotInfluenceEachOther() {
        fun aloneA() = RatText.ratToString(ctx(10, 32), rat(1, 7), NumberFormat.Float, 10, 32)
        fun aloneB() = RatText.ratToString(ctx(16, 64), rat(1, 7), NumberFormat.Float, 16, 64)
        val expectedA = aloneA()
        val expectedB = aloneB()
        val a = ctx(10, 32)
        val b = ctx(16, 64)
        repeat(3) {
            assertEquals(expectedA, RatText.ratToString(a, rat(1, 7), NumberFormat.Float, 10, 32))
            assertEquals(expectedB, RatText.ratToString(b, rat(1, 7), NumberFormat.Float, 16, 64))
        }
        assertTrue(expectedA != expectedB)
    }

    @Test
    fun firstConfigurationHoldsThePrecomputedConstants() {
        val c = ctx(10, 32)
        assertEquals(RatConstTable.rationals["pi"], c.rat("pi"))
        assertEquals(RatConstTable.numbers["num_one"], c.num("num_one"))
    }
}
