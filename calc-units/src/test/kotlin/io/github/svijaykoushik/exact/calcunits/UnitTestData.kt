package io.github.svijaykoushik.exact.calcunits

import java.io.File

/** Reads the unit files of the repository's `testdata` directory (TAB-separated, `#` lines are comments). */
internal object UnitTestData {
    private val dir: File = File(requireNotNull(System.getProperty("testdata.dir")) { "testdata.dir is not set" })

    fun rows(name: String): List<List<String>> =
        File(dir, name).readLines(Charsets.UTF_8)
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { it.split('\t') }

    /** Replays the steps of a vector (`cat:` `from:` `to:` `k:` `swap`, or `-`) on [converter]. */
    fun replay(converter: UnitConverter, steps: String) {
        if (steps == "-" || steps.isEmpty()) return
        for (step in steps.split(' ')) {
            when {
                step.startsWith("cat:") -> {
                    val id = step.substring(4).toInt()
                    converter.selectCategory(converter.categories.first { it.id == id })
                }
                step.startsWith("from:") -> {
                    val id = step.substring(5).toInt()
                    converter.selectFromUnit(converter.state.units.first { it.id == id })
                }
                step.startsWith("to:") -> {
                    val id = step.substring(3).toInt()
                    converter.selectToUnit(converter.state.units.first { it.id == id })
                }
                step.startsWith("k:") -> converter.press(key(step.substring(2)))
                step == "swap" -> converter.swap()
                else -> error("unknown step $step")
            }
        }
    }

    fun key(name: String): ConverterKey = ConverterKey.valueOf(name.replaceFirstChar { it.uppercase() })

    /** The final state in the column layout of units-vectors.tsv: from, to, fromUnit, toUnit, category, maxdigits, switched. */
    fun summary(state: ConverterState): List<String> = listOf(
        state.fromText,
        state.toText,
        state.fromUnit.id.toString(),
        state.toUnit.id.toString(),
        state.category.id.toString(),
        state.maxDigitsCount.toString(),
        if (state.switchedActive) "1" else "0",
    )
}
