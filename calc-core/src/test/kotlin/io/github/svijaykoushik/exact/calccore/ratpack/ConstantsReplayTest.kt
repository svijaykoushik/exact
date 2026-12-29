package io.github.svijaykoushik.exact.calccore.ratpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every constant the context holds, after each recorded history of `ChangeConstants` calls, against the oracle. */
class ConstantsReplayTest {
    @Test
    fun everyConstantMatchesTheOracle() {
        val vectors = TestRpVectors.load("ratpack-const.tsv")
        assertTrue("too few constant vectors: ${vectors.size}", vectors.size >= 410)
        val started = System.nanoTime()
        val mismatches = RpReplay.replay(vectors, RpKotlinEngine())
        println("constants: ${vectors.size} compared in ${(System.nanoTime() - started) / 1_000_000} ms, ${mismatches.size} differences")
        assertTrue(
            "${mismatches.size} of ${vectors.size} differ; first: ${mismatches.take(10).joinToString("\n")}",
            mismatches.isEmpty(),
        )
    }

    @Test
    fun bitsOfPrecisionGrowsOnlyOnTheGrowthBranch() {
        val ctx = RatContext()
        assertEquals(2880, ctx.bitsOfPrecision)
        ctx.configure(10, 32)
        assertEquals(2880, ctx.bitsOfPrecision)
        ctx.configure(10, 128)
        assertEquals(9 * 10 * 128, ctx.bitsOfPrecision)
        ctx.configure(10, 32)
        assertEquals(9 * 10 * 128, ctx.bitsOfPrecision)
    }

    @Test
    fun everyConfigurationHistoryCompletesWithoutAnyHook() {
        for ((radix, precision) in listOf(10 to 32, 10 to 128, 16 to 64, 2 to 64, 8 to 32, 16 to 16, 2 to 32)) {
            RatContext().configure(radix, precision)
        }
    }
}
