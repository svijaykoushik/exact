package io.github.svijaykoushik.exact.calccore.vectors

import java.io.File

/** Locates the repository's testdata directory (Gradle sets the system property). */
object TestVectors {
    private val dir: File = File(requireNotNull(System.getProperty("testdata.dir")) { "testdata.dir not set" })

    fun commandTable(): Map<String, Int> = VectorFile.parseCommands(File(dir, "commands.tsv").readText(Charsets.UTF_8))

    fun operationTable(): Map<String, String> = VectorFile.parseOps(File(dir, "manager-ops.tsv").readText(Charsets.UTF_8))

    /** Names of all committed vector files. */
    val vectorFileNames = listOf(
        "upstream-manager.tsv",
        "oracle-generated.tsv",
        "engine-basic.tsv",
        "engine-scientific.tsv",
        "engine-programmer.tsv",
        "engine-long.tsv",
        "memory-history.tsv",
        "engine-locale-comma.tsv",
        "engine-locale-dot.tsv",
        "engine-locale-indian.tsv",
        "engine-locale-nogroup.tsv",
        "session-vectors.tsv",
        "session-programmer-vectors.tsv",
    )

    /** Manager vector files present in testdata (those whose column header starts with the manager vector columns). */
    fun managerVectorFilesOnDisk(): List<String> =
        (dir.listFiles() ?: emptyArray()).filter { it.name.endsWith(".tsv") }
            .filter { f -> f.useLines { lines -> lines.any { it.startsWith("# columns: id | mode | commands") } } }
            .map { it.name }.sorted()

    /** Ids listed in engine-replay-exclusions.tsv with their reason. */
    fun replayExclusions(): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        text("engine-replay-exclusions.tsv").split("\n").forEachIndexed { i, line ->
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            val cells = line.split("\t")
            if (cells.size != 2 || cells[1].isBlank()) throw VectorFormatException("engine-replay-exclusions.tsv:${i + 1}: need 'id TAB reason'")
            out[cells[0]] = cells[1]
        }
        return out
    }

    fun text(name: String): String = File(dir, name).readText(Charsets.UTF_8)

    fun separators(name: String): VectorFile.Separators? = VectorFile.separators(text(name), name)

    fun load(name: String): List<Vector> = VectorFile.parse(text(name), name)

    /** All committed vectors; ids are unique across the whole set. */
    fun loadAll(): List<Vector> {
        val all = vectorFileNames.flatMap { load(it) }
        val dup = all.groupBy { it.id }.filterValues { it.size > 1 }.keys
        if (dup.isNotEmpty()) throw VectorFormatException("duplicate vector ids across files: $dup")
        return all
    }
}
