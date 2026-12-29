package io.github.svijaykoushik.exact.calcunits

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Replays testdata/units-vectors.tsv (produced by upstream's converter) and compares exactly. */
class UnitVectorsReplayTest {
    @Test
    fun everyVectorMatchesTheOracleExactly() {
        val rows = UnitTestData.rows("units-vectors.tsv")
        assertTrue("no vectors read", rows.size > 3000)
        val failures = mutableListOf<String>()
        for (row in rows) {
            assertEquals("columns of ${row[0]}", 11, row.size)
            val (id, region, steps) = row
            val expected = row.subList(3, 10)
            val converter = UnitConverter(region)
            val actual = try {
                UnitTestData.replay(converter, steps)
                UnitTestData.summary(converter.state)
            } catch (e: Exception) {
                listOf("threw $e")
            }
            if (actual != expected) failures += "$id [$steps]: expected $expected but was $actual"
        }
        assertTrue(
            "${failures.size} of ${rows.size} vectors differ; first:\n" + failures.take(20).joinToString("\n"),
            failures.isEmpty(),
        )
    }
}
