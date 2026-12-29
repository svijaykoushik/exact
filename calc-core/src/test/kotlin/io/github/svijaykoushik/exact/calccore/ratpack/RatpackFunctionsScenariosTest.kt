package io.github.svijaykoushik.exact.calccore.ratpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.fail
import org.junit.Test

/**
 * The scenarios of the `ratpack-functions` spec, stated directly. Expected values were produced by the Microsoft
 * oracle (`oracle-ratpack`) and are written out here so the scenario reads on its own; the vector replays cover
 * the same functions at scale.
 */
class RatpackFunctionsScenariosTest {
    private fun ctx(radix: Int = 10, precision: Int = 32) = RatContext().also { it.configure(radix, precision) }
    private fun rat(p: Int, q: Int = 1) = RpRat(Num.i32tonum(p, BASEX), Num.i32tonum(q, BASEX))

    private fun assertError(code: Int, block: () -> Unit) {
        try {
            block()
            fail("expected calculation error 0x${Integer.toHexString(code)}")
        } catch (e: CalcException) {
            assertEquals(code, e.code)
        }
    }

    // Requirement: Exponentials, logarithms, powers and roots

    @Test
    fun exponential() {
        val e = RatExp.exprat(ctx(), rat(1), 10, 32)
        assertEquals(
            "+:0:5fc225b8,4143e0ea,68de2e98,63a5a17b,1124fd|+:0:7892b364,24ccab22,51f3c0c4,5182137b,64e9e",
            e.toString(),
        )
    }

    @Test
    fun logarithmOfNonPositive() {
        assertError(CalcError.DOMAIN) { RatExp.lograt(ctx(), rat(0), 32) }
        assertError(CalcError.DOMAIN) { RatExp.lograt(ctx(), rat(-2), 32) }
    }

    @Test
    fun power() {
        val c = ctx()
        assertEquals("+:0:1|+:0:1", RatExp.powrat(c, rat(0), rat(0), 10, 32).toString())
        assertEquals("-:0:200|+:0:1", RatExp.powrat(c, rat(-8), rat(3), 10, 32).toString()) // -512
        assertEquals("-:0:2|+:0:1", RatExp.powrat(c, rat(-8), rat(1, 3), 10, 32).toString()) // cube root of -8
    }

    // Requirement: Trigonometric, inverse and hyperbolic functions

    @Test
    fun angleUnits() {
        val c = ctx()
        assertEquals(
            "+:0:6e88304b,25261773,6b4e3f03,78fcc2b7,4f7|+:0:5d1060bd,4a4c2ee7,569c7e06,71f9856f,9ef",
            RatTrig.sinanglerat(c, rat(30), AngleType.Degrees, 10, 32).toString(),
        )
        assertEquals(
            "+:0:61d5f8d1,5cc06260,4f595718,75044622,88321|+:0:1b5d5a9a,79765fc3,657180cc,5f092563,110643",
            RatTrig.sinanglerat(c, rat(355, 678), AngleType.Radians, 10, 32).toString(),
        )
        assertEquals(
            "+:0:2a9aeed0,74b93475,40c14889,1baff3ec,896b89|+:0:1e2869f8,686eb9a6,486aeab9,b51b551,12eb196",
            RatTrig.sinanglerat(c, rat(30), AngleType.Gradians, 10, 32).toString(),
        )
    }

    @Test
    fun trigonometricDomainErrors() {
        assertError(CalcError.DOMAIN) { RatTrig.asinrat(ctx(), rat(2), 10, 32) }
        assertError(CalcError.DOMAIN) { RatTrig.tananglerat(ctx(), rat(90), AngleType.Degrees, 10, 32) }
    }

    // Requirement: Factorial

    @Test
    fun integerFactorial() {
        assertEquals("+:0:78|+:0:1", RatFact.factrat(ctx(), rat(5), 10, 32).toString()) // 120
    }

    @Test
    fun factorialOutOfRange() {
        assertError(CalcError.OVERFLOW) { RatFact.factrat(ctx(), rat(3250), 10, 32) }
    }

    // Requirement: Bitwise operations and shifts

    @Test
    fun bitwise() {
        val c = ctx()
        assertEquals("+:0:8|+:0:1", RatLogic.andrat(c, rat(12), rat(10), 10, 32).toString())
        assertEquals("+:0:e|+:0:1", RatLogic.orrat(c, rat(12), rat(10), 10, 32).toString())
        assertEquals("+:0:6|+:0:1", RatLogic.xorrat(c, rat(12), rat(10), 10, 32).toString())
    }

    @Test
    fun unsignedSixtyFourBitConversion() {
        val twoTo32Plus5 = RpRat(RawCodec.number("+:0:5,2"), Num.i32tonum(1, BASEX)) // 2 * 2^31 + 5
        assertEquals(4294967301L, RatLogic.rattoUi64(ctx(), twoTo32Plus5, 10, 32))
    }

    // Requirement: Remainder and modulo

    @Test
    fun negativeOperands() {
        val c = ctx()
        assertEquals("+:0:2|+:0:1", RatLogic.modrat(c, rat(-7), rat(3)).toString())
        assertEquals("-:0:1|+:0:1", RatArith.remrat(c, rat(-7), rat(3)).toString())
    }

    @Test
    fun zeroDivisor() {
        assertError(CalcError.INDEFINITE) { RatArith.remrat(ctx(), rat(7), rat(0)) }
        assertEquals(rat(7), RatLogic.modrat(ctx(), rat(7), rat(0)))
    }

    // Requirement: Transcendental constants

    @Test
    fun growthBranchConstants() {
        val grown = ctx(10, 128)
        val table = ctx(10, 32)
        assertNotEquals(table.rat("pi"), grown.rat("pi"))
        val pi = TestRpVectors.load("ratpack-const.tsv").first { it.history == listOf(10 to 128) && it.operands == listOf("pi") }
        assertEquals(pi.expected, grown.rat("pi").toString())
    }

    @Test
    fun noPlaceholderHook() {
        for ((radix, precision) in listOf(10 to 32, 10 to 128, 16 to 64, 2 to 64, 8 to 32)) ctx(radix, precision)
    }
}
