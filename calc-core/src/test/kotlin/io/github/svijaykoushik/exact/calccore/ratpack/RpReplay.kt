package io.github.svijaykoushik.exact.calccore.ratpack

import io.github.svijaykoushik.exact.calccore.vectors.Mismatch

/** An implementation of the Ratpack operations under test: returns the result in the oracle's text encoding. */
fun interface RpEngine {
    fun execute(vector: RpVector): String
}

object RpReplay {
    /** Replays [vectors]; results are compared as exact text. */
    fun replay(vectors: List<RpVector>, engine: RpEngine): List<Mismatch> {
        val out = ArrayList<Mismatch>()
        for (v in vectors) {
            val actual = try {
                engine.execute(v)
            } catch (e: CalcException) {
                "throw:0x" + Integer.toHexString(e.code)
            }
            if (actual != v.expected) out += Mismatch(v.id, "${v.op} result", v.expected, actual)
        }
        return out
    }
}
