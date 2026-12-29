package io.github.svijaykoushik.exact.calccore.vectors

/** One golden vector. See testdata/README.md for the file format. */
data class Vector(
    val id: String,
    val mode: String,
    val commands: List<String>,
    val primary: String,
    /** null = not asserted. */
    val expression: String?,
    /** null = not asserted. */
    val error: Boolean?,
    val provenance: String,
    /** Callback counts (see testdata/README.md); null = file declares no callbacks column, nothing asserted. */
    val callbacks: String? = null,
    /** Manager state (see testdata/README.md); null = file declares no state column, nothing asserted. */
    val state: String? = null,
)

class VectorFormatException(message: String) : Exception(message)

object VectorFile {
    const val NOT_ASSERTED = "@"
    val FIELDS = listOf("id", "mode", "commands", "primary", "expression", "error", "provenance")
    const val CALLBACKS = "callbacks"
    const val STATE = "state"
    val MODES = setOf("basic", "scientific", "programmer")

    /** The separators a file declares in a `# separators:` header line. */
    data class Separators(val decimal: Char, val thousand: Char, val grouping: String)

    private val SEPARATORS = Regex("^# separators: decimal=(\\S) thousand=(\\S) grouping=((?:\\d+;)*0)\\s*$")

    /** The file's declared separators, or null when it declares none; an invalid declaration fails naming file and line. */
    fun separators(text: String, source: String): Separators? {
        var found: Separators? = null
        text.split("\n").forEachIndexed { i, line ->
            if (!line.startsWith("# separators:")) return@forEachIndexed
            val m = SEPARATORS.matchEntire(line) ?: throw VectorFormatException("$source:${i + 1}: invalid separators declaration '$line'")
            if (found != null) throw VectorFormatException("$source:${i + 1}: separators declared twice")
            found = Separators(m.groupValues[1][0], m.groupValues[2][0], m.groupValues[3])
        }
        return found
    }

    /** Parses and validates one vector file; [source] is only used in messages. */
    fun parse(text: String, source: String): List<Vector> {
        val vectors = ArrayList<Vector>()
        val seen = HashSet<String>()
        val declaredColumns = text.split("\n").filter { it.startsWith("# columns:") }
            .flatMap { it.removePrefix("# columns:").substringBefore("(").split("|").map { c -> c.trim() } }
        val declared = CALLBACKS in declaredColumns
        val hasState = STATE in declaredColumns
        if (hasState && !declared) throw VectorFormatException("$source: the state column needs the callbacks column")
        val columns = FIELDS + (if (declared) listOf(CALLBACKS) else emptyList()) + (if (hasState) listOf(STATE) else emptyList())
        text.split("\n").forEachIndexed { index, line ->
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            val where = "$source:${index + 1}"
            val cells = line.split("\t")
            val id = cells[0]
            if (cells.size < columns.size) {
                throw VectorFormatException(
                    "$where: vector '$id' is missing field '${columns[cells.size]}' (found ${cells.size} of ${columns.size} fields)",
                )
            }
            if (cells.size > columns.size) {
                throw VectorFormatException("$where: vector '$id' has ${cells.size} fields, expected ${columns.size}")
            }
            fun field(i: Int): String = try {
                unescape(cells[i])
            } catch (e: IllegalArgumentException) {
                throw VectorFormatException("$where: vector '$id' field '${columns[i]}': ${e.message}")
            }
            fun require(name: String, value: String) {
                if (value.isEmpty()) throw VectorFormatException("$where: vector '$id' has empty required field '$name'")
            }
            require("id", id)
            if (!seen.add(id)) throw VectorFormatException("$where: duplicate vector id '$id'")
            val mode = field(1)
            if (mode !in MODES) throw VectorFormatException("$where: vector '$id' has unknown mode '$mode'")
            val commands = field(2).let { if (it.isEmpty()) emptyList() else it.split(" ") }
            val error = when (val e = field(5)) {
                "ok" -> false
                "err" -> true
                NOT_ASSERTED -> null
                else -> throw VectorFormatException("$where: vector '$id' has invalid error flag '$e'")
            }
            val provenance = field(6)
            require("provenance", provenance)
            if (!provenance.startsWith("upstream-test ") && !provenance.startsWith("oracle ")) {
                throw VectorFormatException("$where: vector '$id' has unrecognised provenance '$provenance'")
            }
            val expression = field(4)
            vectors += Vector(
                id = id,
                mode = mode,
                commands = commands,
                primary = field(3),
                expression = if (expression == NOT_ASSERTED) null else expression,
                error = error,
                provenance = provenance,
                callbacks = if (declared) field(7) else null,
                state = if (hasState) field(8) else null,
            )
        }
        return vectors
    }

    /** Parses `name TAB id` lines of commands.tsv. */
    fun parseCommands(text: String): Map<String, Int> {
        val table = LinkedHashMap<String, Int>()
        text.split("\n").forEachIndexed { index, line ->
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            val cells = line.split("\t")
            val id = cells.getOrNull(1)?.toIntOrNull()
            if (cells.size != 2 || id == null) throw VectorFormatException("commands.tsv:${index + 1}: bad line '$line'")
            if (table.put(cells[0], id) != null) throw VectorFormatException("commands.tsv:${index + 1}: duplicate name '${cells[0]}'")
        }
        return table
    }

    /** Checks the header carries the Microsoft notice that data derived from upstream must have. */
    fun checkAttribution(text: String, source: String) {
        val comments = text.split("\n").filter { it.startsWith("#") }.joinToString("\n")
        if ("Copyright (c) Microsoft Corporation" !in comments || "MIT License" !in comments) {
            throw VectorFormatException("$source: header lacks the Microsoft copyright and MIT license notice")
        }
    }

    /** Parses `name TAB argument TAB ...` lines of manager-ops.tsv: operation name to argument kind (none, index, flag). */
    fun parseOps(text: String): Map<String, String> {
        val ops = LinkedHashMap<String, String>()
        text.split("\n").forEachIndexed { index, line ->
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            val cells = line.split("\t")
            if (cells.size < 2 || cells[1] !in setOf("none", "index", "flag")) {
                throw VectorFormatException("manager-ops.tsv:${index + 1}: bad line '$line'")
            }
            if (ops.put(cells[0], cells[1]) != null) throw VectorFormatException("manager-ops.tsv:${index + 1}: duplicate name '${cells[0]}'")
        }
        return ops
    }

    /** A command-list token that is a manager operation: its name and index (null when it takes none). */
    class Operation(val name: String, val argument: Int?)

    /** Parses [token] as a manager operation per [ops]; null when it is not one. Throws when it has a wrong argument. */
    fun parseOperation(token: String, ops: Map<String, String>): Operation? {
        val name = token.substringBefore(":")
        val kind = ops[name] ?: return null
        val hasArg = ":" in token
        val arg = token.substringAfter(":", "")
        return when {
            kind == "none" && hasArg -> throw VectorFormatException("operation '$name' takes no argument: '$token'")
            kind != "none" && arg.toIntOrNull()?.takeIf { it >= 0 } == null ->
                throw VectorFormatException("operation '$name' needs a numeric argument: '$token'")
            else -> Operation(name, if (kind == "none") null else arg.toInt())
        }
    }

    /** Checks every command token of [vectors] is a command name of [table] or a valid operation of [ops]. */
    fun checkCommands(vectors: List<Vector>, table: Map<String, Int>, ops: Map<String, String> = emptyMap()) {
        for (v in vectors) {
            val unknown = v.commands.filter { token ->
                if (token in table) return@filter false
                val operation = try {
                    parseOperation(token, ops)
                } catch (e: VectorFormatException) {
                    throw VectorFormatException("vector '${v.id}': ${e.message}")
                }
                operation == null
            }
            if (unknown.isNotEmpty()) throw VectorFormatException("vector '${v.id}' uses unknown commands $unknown")
        }
    }

    internal fun unescape(s: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c != '\\') {
                out.append(c)
                i++
                continue
            }
            val n = s.getOrNull(i + 1) ?: throw IllegalArgumentException("dangling backslash")
            out.append(
                when (n) {
                    '\\' -> '\\'
                    't' -> '\t'
                    'n' -> '\n'
                    else -> throw IllegalArgumentException("bad escape \\$n")
                },
            )
            i += 2
        }
        return out.toString()
    }
}
