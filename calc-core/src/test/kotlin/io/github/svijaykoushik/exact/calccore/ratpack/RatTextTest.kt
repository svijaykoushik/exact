package io.github.svijaykoushik.exact.calccore.ratpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RatTextTest {
    @Test
    fun replayOfGeneratedStringVectorsHasNoDifferences() {
        val vectors = TestRpVectors.load("ratpack-text.tsv")
        val started = System.nanoTime()
        val mismatches = RpReplay.replay(vectors, RpKotlinEngine())
        println("replayed ${vectors.size} string vectors in ${(System.nanoTime() - started) / 1_000_000} ms, ${mismatches.size} differences")
        assertTrue(
            "${mismatches.size} of ${vectors.size} differ; first: ${mismatches.take(10).joinToString("\n")}",
            mismatches.isEmpty(),
        )
    }

    private fun context(radix: Int = 10, precision: Int = 32) = RatContext().also { it.configure(radix, precision) }

    private fun rat(num: Long, den: Long) = Conv.i32torat(0).let { RpRat(Num.i32tonum(num.toInt(), BASEX), Num.i32tonum(den.toInt(), BASEX)) }

    @Test
    fun thirdIsShownToTheWorkingPrecision() {
        val ctx = context()
        assertEquals("0.33333333333333333333333333333333", RatText.ratToString(ctx, rat(1, 3), NumberFormat.Float, 10, 32))
        assertEquals("0.66666666666666666666666666666667", RatText.ratToString(ctx, rat(2, 3), NumberFormat.Float, 10, 32))
        assertEquals("7", RatText.ratToString(ctx, rat(7, 1), NumberFormat.Float, 10, 32))
    }

    @Test
    fun engineeringExponentIsAMultipleOfThree() {
        val ctx = context()
        assertEquals("1.2345e+3", RatText.ratToString(ctx, rat(12345, 10), NumberFormat.Engineering, 10, 32))
        assertEquals("123.45e+3", RatText.ratToString(ctx, rat(123450, 1), NumberFormat.Engineering, 10, 32))
        assertEquals("1.2345e+5", RatText.ratToString(ctx, rat(123450, 1), NumberFormat.Scientific, 10, 32))
    }

    @Test
    fun parsing() {
        val ctx = context()
        assertNull(RatText.stringToNumber(ctx, "", 10, 32))
        // upstream pads cdigit up to the string length, so a lone sign is not rejected: it yields an empty number
        assertEquals("-:0:", RatText.stringToNumber(ctx, "-", 10, 32).toString())
        assertEquals("+:0:5,2,1", RatText.stringToNumber(ctx, "125", 10, 32).toString())
        assertEquals("-:-1:5,2,1", RatText.stringToNumber(ctx, "-12.5", 10, 32).toString())
    }
}
