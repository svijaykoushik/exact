// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalculatorUnitTests/RationalTest.cpp

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.CalcError
import io.github.svijaykoushik.exact.calccore.ratpack.CalcException
import io.github.svijaykoushik.exact.calccore.ratpack.NumberFormat
import io.github.svijaykoushik.exact.calccore.ratpack.RatArith
import io.github.svijaykoushik.exact.calccore.ratpack.RatContext
import io.github.svijaykoushik.exact.calccore.ratpack.RpNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** The expectations of upstream `RationalTest`; each test names the upstream `TEST_METHOD` it ports. */
class RationalTest {
    private val m = RationalMath(RatContext().also { it.configure(10, 128) }) // TEST_CLASS_INITIALIZE: ChangeConstants(10, 128)

    private fun r(i: Int) = Rational.of(i)
    private fun n(sign: Int, vararg limbs: Int) = RpNumber(sign, 0, limbs)
    private fun rat(p: RpNumber, q: RpNumber) = Rational(p, q)
    private fun str(x: Rational) = m.toString(x, 10, NumberFormat.Float, 8)

    private fun assertEq(expected: Int, actual: Rational) = assertTrue("expected $expected but was $actual", m.eq(actual, r(expected)))

    private fun assertError(code: Int, block: () -> Unit) {
        try {
            block()
            fail("expected error 0x${Integer.toHexString(code)}")
        } catch (e: CalcException) {
            assertEquals(code, e.code)
        }
    }

    @Test
    fun testModuloOperandsNotModified() = with(m) {
        val rat25 = r(25)
        val ratMinus25 = r(-25)
        val rat4 = r(4)
        val ratMinus4 = r(-4)
        assertEq(1, mod(rat25, rat4))
        assertEq(25, rat25)
        assertEq(4, rat4)
        assertEq(-3, mod(rat25, ratMinus4))
        assertEq(25, rat25)
        assertEq(-4, ratMinus4)
        assertEq(-1, mod(ratMinus25, ratMinus4))
        assertEq(-25, ratMinus25)
        assertEq(3, mod(ratMinus25, rat4))
        assertEq(-25, ratMinus25)
        assertEq(4, rat4)
    }

    @Test
    fun testInt32MinIntegerPower() {
        val result = Rational(RatArith.ratpowi32(m.ctx, r(-1).toRpRat(), Int.MIN_VALUE, RATIONAL_PRECISION))
        assertEq(1, result)
    }

    @Test
    fun testShiftCountsOutsideSupportedRange() = with(m) {
        for (count in listOf(-100001, 100001, Int.MIN_VALUE, Int.MAX_VALUE)) {
            for (shiftLeft in listOf(false, true)) {
                assertError(CalcError.DOMAIN) { if (shiftLeft) r(4) shl r(count) else r(4) shr r(count) }
            }
        }
    }

    @Test
    fun testSupportedShiftCounts() = with(m) {
        assertEq(8, r(4) shl r(1))
        assertEq(2, r(4) shr r(1))
        assertEq(2, r(4) shl r(-1))
        assertEq(8, r(4) shr r(-1))
        assertEq(4, r(4) shl r(0))
        assertEq(4, r(4) shr r(0))
        for (count in listOf(-100000, 100000)) {
            assertTrue(ne(r(1) shl r(count), r(0)))
            assertTrue(ne(r(1) shr r(count), r(0)))
        }
    }

    @Test
    fun testZeroShiftPreservesFastPath() = with(m) {
        for (count in listOf(Int.MIN_VALUE, Int.MAX_VALUE)) {
            assertEq(0, r(0) shl r(count))
            assertEq(0, r(0) shr r(count))
        }
    }

    @Test
    fun testModuloInteger() = with(m) {
        assertEq(426, mod(r(426), r(56478)))
        assertEq(246, mod(r(56478), r(426)))
        assertEq(8113, mod(r(-643), r(8756)))
        assertEq(-8113, mod(r(643), r(-8756)))
        assertEq(-643, mod(r(-643), r(-8756)))
        assertEq(0, mod(r(1000), r(250)))
        assertEq(0, mod(r(1000), r(-250)))
    }

    @Test
    fun testModuloZero() = with(m) {
        assertEq(343654332, mod(r(343654332), r(0)))
        assertEq(0, mod(r(0), r(8756)))
        assertEq(0, mod(r(0), r(-242)))
        assertEq(0, mod(r(0), r(0)))
        assertEq(11621, mod(rat(n(1, 23242), n(1, 2)), rat(n(1, 0), n(1, 23))))
    }

    @Test
    fun testModuloRational() = with(m) {
        assertEquals("2.5", str(mod(rat(n(1, 250), n(1, 100)), r(89))))
        assertEquals("0.5", str(mod(rat(n(1, 3330), n(1, 1332)), r(1))))
        assertEquals("2.5", str(mod(rat(n(1, 12250), n(1, 100)), r(10))))
        assertEquals("7.5", str(mod(rat(n(-1, 12250), n(1, 100)), r(10))))
        assertEquals("-2.5", str(mod(rat(n(-1, 12250), n(1, 100)), r(-10))))
        assertEquals("-7.5", str(mod(rat(n(1, 12250), n(1, 100)), r(-10))))
        assertEquals("0.33333333", str(mod(rat(n(1, 1000), n(1, 3)), r(1))))
        assertEquals("-6.6666667", str(mod(rat(n(1, 1000), n(1, 3)), r(-10))))
        assertEquals("0.71", str(mod(r(834345), rat(n(1, 103), n(1, 100)))))
        assertEquals("-0.32", str(mod(r(834345), rat(n(-1, 103), n(1, 100)))))
    }

    @Test
    fun testRemainderOperandsNotModified() = with(m) {
        val rat25 = r(25)
        val ratMinus25 = r(-25)
        val rat4 = r(4)
        val ratMinus4 = r(-4)
        assertEq(1, rat25 % rat4)
        assertEq(25, rat25)
        assertEq(4, rat4)
        assertEq(1, rat25 % ratMinus4)
        assertEq(-4, ratMinus4)
        assertEq(-1, ratMinus25 % ratMinus4)
        assertEq(-25, ratMinus25)
        assertEq(-1, ratMinus25 % rat4)
        assertEq(4, rat4)
    }

    @Test
    fun testRemainderInteger() = with(m) {
        assertEq(426, r(426) % r(56478))
        assertEq(246, r(56478) % r(426))
        assertEq(-643, r(-643) % r(8756))
        assertEq(643, r(643) % r(-8756))
        assertEq(-643, r(-643) % r(-8756))
        assertEq(0, r(-124) % r(-124))
        assertEq(0, r(24) % r(24))
    }

    @Test
    fun testRemainderZero() = with(m) {
        assertEq(0, r(0) % r(3654))
        assertEq(0, r(0) % r(-242))
        for (number in listOf(343654332, 0, -23423)) {
            assertError(CalcError.INDEFINITE) { r(number) % r(0) }
            assertError(CalcError.INDEFINITE) {
                rat(RpNumber(1, number, intArrayOf(0)), n(1, 2)) % rat(n(1, 0), n(1, 23))
            }
        }
    }

    @Test
    fun testRemainderRational() = with(m) {
        assertEquals("2.5", str(rat(n(1, 250), n(1, 100)) % r(89)))
        assertEquals("0.5", str(rat(n(1, 3330), n(1, 1332)) % r(1)))
        assertEquals("2.5", str(rat(n(1, 12250), n(1, 100)) % r(10)))
        assertEquals("-2.5", str(rat(n(-1, 12250), n(1, 100)) % r(10)))
        assertEquals("-2.5", str(rat(n(-1, 12250), n(1, 100)) % r(-10)))
        assertEquals("2.5", str(rat(n(1, 12250), n(1, 100)) % r(-10)))
        assertEquals("0.33333333", str(rat(n(1, 1000), n(1, 3)) % r(1)))
        assertEquals("3.3333333", str(rat(n(1, 1000), n(1, 3)) % r(-10)))
        assertEquals("-3.3333333", str(rat(n(-1, 1000), n(1, 3)) % r(-10)))
        assertEquals("0.71", str(r(834345) % rat(n(1, 103), n(1, 100))))
        assertEquals("0.71", str(r(834345) % rat(n(-1, 103), n(1, 100))))
        assertEquals("-0.71", str(r(-834345) % rat(n(1, 103), n(1, 100))))
    }

    /** `Rational(uint64_t)` and `ToUInt64_t` (not covered upstream): round trip of the 64-bit patterns. */
    @Test
    fun unsigned64RoundTrip() = with(m) {
        for (v in listOf(0L, 1L, 255L, 0xFFFFFFFFL, 0x100000000L, Long.MAX_VALUE, Long.MIN_VALUE, -1L, 0x123456789ABCDEFL)) {
            val back = toUInt64(ofUnsigned64(v))
            assertEquals("round trip of ${java.lang.Long.toUnsignedString(v)}", v, back)
        }
        assertEquals("18446744073709551615", toString(ofUnsigned64(-1L), 10, NumberFormat.Float, 32))
    }

    /** `Rational(Number)` moves a negative exponent into the denominator. */
    @Test
    fun rationalFromNumberWithNegativeExponent() = with(m) {
        val x = Rational.fromNumber(RpNumber(1, -1, intArrayOf(5)))
        assertEquals(1, x.p.sign)
        assertEquals(0, x.p.exp)
        assertEquals(1, x.q.exp)
        assertEquals(5L, x.p.limb(0))
        assertEquals(1L, x.q.limb(0))
    }

    @Test
    fun equalityOperatorIsRejected() {
        try {
            @Suppress("ReplaceCallWithBinaryOperator")
            r(1).equals(r(1))
            fail("Rational.equals must not be structural")
        } catch (e: UnsupportedOperationException) {
            // expected: use RationalArithmetic.eq
        }
    }
}
