package io.github.svijaykoushik.exact.calccore.vectors

/**
 * Replays manager vectors and reports differences so that the first key that causes a divergence is named.
 * Prefix vectors have ids `engine/<mode>/<sequence>/<prefix length>`; for each sequence only the shortest
 * failing prefix is reported (longer prefixes of a diverged sequence are noise).
 */
object EngineReplay {
    class Report(val total: Int, val mismatches: List<Mismatch>, val failingVectors: Int, val firstFailures: List<String>) {
        val ok get() = mismatches.isEmpty()

        override fun toString(): String =
            "$failingVectors of $total vectors differ; first failures:\n" + firstFailures.take(10).joinToString("\n")
    }

    fun replay(vectors: List<Vector>, engine: VectorEngine): Report {
        val mismatches = VectorReplay.replay(vectors, engine)
        val failing = mismatches.map { it.id }.toSet()
        val shortest = LinkedHashMap<String, Pair<Int, Mismatch>>()
        for (m in mismatches) {
            val (seq, k) = splitPrefixId(m.id)
            val cur = shortest[seq]
            if (cur == null || k < cur.first) shortest[seq] = k to m
        }
        val byId = vectors.associateBy { it.id }
        val lines = shortest.values.map { (_, m) ->
            val v = byId.getValue(m.id)
            "$m  [${v.mode}: ${v.commands.joinToString(" ")}]"
        }
        return Report(vectors.size, mismatches, failing.size, lines)
    }

    /** `engine/basic/12/5` -> (`engine/basic/12`, 5); any other id -> (id, 0). */
    internal fun splitPrefixId(id: String): Pair<String, Int> {
        if (!id.startsWith("engine/")) return id to 0
        val cut = id.lastIndexOf('/')
        val k = id.substring(cut + 1).toIntOrNull() ?: return id to 0
        return id.substring(0, cut) to k
    }
}
