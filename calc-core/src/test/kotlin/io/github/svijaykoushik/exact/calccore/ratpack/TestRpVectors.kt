package io.github.svijaykoushik.exact.calccore.ratpack

import io.github.svijaykoushik.exact.calccore.vectors.TestVectors

/** Committed Ratpack vector files and which of them the current engine is expected to pass. */
object TestRpVectors {
    fun load(name: String): List<RpVector> = RpVectorFile.parse(TestVectors.text(name), name)
}
