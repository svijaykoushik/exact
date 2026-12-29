package io.github.svijaykoushik.exact.calccore.ratpack

import org.junit.Assert.assertTrue
import org.junit.Test

class RatArithTest {
    @Test
    fun replayOfGeneratedRationalVectorsHasNoDifferences() {
        val vectors = TestRpVectors.load("ratpack-rat.tsv")
        val started = System.nanoTime()
        val mismatches = RpReplay.replay(vectors, RpKotlinEngine())
        println("replayed ${vectors.size} rational vectors in ${(System.nanoTime() - started) / 1_000_000} ms, ${mismatches.size} differences")
        assertTrue(
            "${mismatches.size} of ${vectors.size} differ; first: ${mismatches.take(10).joinToString("\n")}",
            mismatches.isEmpty(),
        )
    }
}
