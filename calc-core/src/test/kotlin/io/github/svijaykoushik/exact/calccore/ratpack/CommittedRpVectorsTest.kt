package io.github.svijaykoushik.exact.calccore.ratpack

import io.github.svijaykoushik.exact.calccore.vectors.VectorFile
import org.junit.Assert.assertTrue
import org.junit.Test

class CommittedRpVectorsTest {
    /** Every committed Ratpack vector file; add new families here as they are generated. */
    private val files = listOf("ratpack-const.tsv", "ratpack-numprim.tsv", "ratpack-conv.tsv", "ratpack-rat.tsv", "ratpack-text.tsv", "ratpack-exp.tsv", "ratpack-trig.tsv", "ratpack-hyp.tsv", "ratpack-fact.tsv", "ratpack-logic.tsv")

    @Test
    fun committedRatpackVectorFilesLoadValidateAndCarryTheNotice() {
        val ids = HashSet<String>()
        for (name in files) {
            VectorFile.checkAttribution(io.github.svijaykoushik.exact.calccore.vectors.TestVectors.text(name), name)
            val vectors = TestRpVectors.load(name)
            assertTrue("$name is empty", vectors.isNotEmpty())
            for (v in vectors) assertTrue("duplicate id ${v.id} across files", ids.add(v.id))
        }
    }
}
