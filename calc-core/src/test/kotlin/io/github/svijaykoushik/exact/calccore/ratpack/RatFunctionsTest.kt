package io.github.svijaykoushik.exact.calccore.ratpack

import org.junit.Assert.assertTrue
import org.junit.Test

/** Replays the generated vectors of the Ratpack function layer (exp/log/pow, trigonometry, hyperbolic, factorial, logic). */
class RatFunctionsTest {
    private fun replay(file: String) {
        val vectors = TestRpVectors.load(file)
        val started = System.nanoTime()
        val mismatches = RpReplay.replay(vectors, RpKotlinEngine())
        println("replayed ${vectors.size} vectors of $file in ${(System.nanoTime() - started) / 1_000_000} ms, ${mismatches.size} differences")
        assertTrue(
            "${mismatches.size} of ${vectors.size} differ in $file; first: ${mismatches.take(10).joinToString("\n")}",
            mismatches.isEmpty(),
        )
    }

    @Test fun exponentialsLogarithmsPowers() = replay("ratpack-exp.tsv")

    @Test fun trigonometry() = replay("ratpack-trig.tsv")

    @Test fun hyperbolic() = replay("ratpack-hyp.tsv")

    @Test fun factorial() = replay("ratpack-fact.tsv")

    @Test fun logic() = replay("ratpack-logic.tsv")
}
