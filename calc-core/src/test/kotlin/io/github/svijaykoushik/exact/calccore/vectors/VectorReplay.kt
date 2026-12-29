package io.github.svijaykoushik.exact.calccore.vectors

data class VectorResult(
    val primary: String,
    val expression: String,
    val error: Boolean,
    val callbacks: String? = null,
    val state: String? = null,
)

/** Implemented by an engine under test. Later changes supply the real one. */
fun interface VectorEngine {
    /** Starts from a reset engine, applies the mode command for [mode], then sends [commands] in order. */
    fun run(mode: String, commands: List<String>): VectorResult
}

data class Mismatch(val id: String, val field: String, val expected: String, val actual: String) {
    override fun toString() = "vector '$id': $field expected \"$expected\" but was \"$actual\""
}

object VectorReplay {
    /** Replays [vectors]; every comparison is exact string equality (no numeric tolerance). */
    fun replay(vectors: List<Vector>, engine: VectorEngine): List<Mismatch> {
        val mismatches = ArrayList<Mismatch>()
        for (v in vectors) {
            val actual = engine.run(v.mode, v.commands)
            if (actual.primary != v.primary) mismatches += Mismatch(v.id, "primary", v.primary, actual.primary)
            if (v.expression != null && actual.expression != v.expression) {
                mismatches += Mismatch(v.id, "expression", v.expression, actual.expression)
            }
            if (v.error != null && actual.error != v.error) {
                mismatches += Mismatch(v.id, "error", v.error.toString(), actual.error.toString())
            }
            if (v.callbacks != null && actual.callbacks != v.callbacks) {
                mismatches += Mismatch(v.id, "callbacks", v.callbacks, actual.callbacks ?: "<not reported>")
            }
            if (v.state != null && actual.state != v.state) {
                mismatches += Mismatch(v.id, "state", v.state, actual.state ?: "<not reported>")
            }
        }
        return mismatches
    }
}
