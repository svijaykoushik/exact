package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.calccore.vectors.TestVectors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The scenarios of the locale requirement of `calculator-engine`, and a check that the replayed files really use their separators. */
class LocaleEngineTest {
    private fun provider(decimal: Char, group: Char, grouping: String) =
        LocaleResourceProvider(LocalizationSettings(LocaleData(decimalSeparator = decimal, groupSeparator = group, grouping = grouping)))

    private fun primary(p: ResourceProvider, vararg keys: String) =
        ManagerVectorEngine(provider = p).run("basic", keys.toList()).primary

    @Test fun decimalComma() = assertEquals("1,5", primary(provider(',', '.', "3;0"), "Command1", "CommandPNT", "Command5"))

    @Test fun indianGrouping() =
        assertEquals("12,34,567", primary(provider('.', ',', "3;2;0"), *"1234567".map { "Command$it" }.toTypedArray()))

    @Test fun defaultUnchanged() {
        assertEquals("1,234,567", primary(DefaultResourceProvider, *"1234567".map { "Command$it" }.toTypedArray()))
        assertEquals("1,234,567", primary(provider('.', ',', "3;0"), *"1234567".map { "Command$it" }.toTypedArray()))
    }

    @Test fun otherIdsComeFromTheEngineTable() {
        val p = provider(',', '.', "3;0")
        for (id in listOf("sDecimal", "sThousand", "sGrouping")) assertTrue(p.getCEngineString(id).isNotEmpty())
        assertEquals(DefaultResourceProvider.getCEngineString("43"), p.getCEngineString("43"))
    }

    @Test fun theReplayedFilesUseTheirSeparators() {
        val expected = mapOf(
            "engine-locale-comma.tsv" to Triple(',', '.', "3;0"),
            "engine-locale-dot.tsv" to Triple('.', ',', "3;0"),
            "engine-locale-indian.tsv" to Triple('.', ',', "3;2;0"),
            "engine-locale-nogroup.tsv" to Triple('.', ',', "0;0"),
        )
        for ((file, t) in expected) {
            val s = TestVectors.separators(file)!!
            assertEquals(file, t, Triple(s.decimal, s.thousand, s.grouping))
        }
        assertTrue(TestVectors.load("engine-locale-comma.tsv").any { it.primary.contains(',') && it.primary.contains('.') })
        assertTrue(TestVectors.load("engine-locale-indian.tsv").any { Regex("\\d,\\d\\d,\\d{3}").containsMatchIn(it.primary) })
        assertTrue(TestVectors.load("engine-locale-nogroup.tsv").none { Regex("\\d,\\d").containsMatchIn(it.primary) })
        assertEquals(null, TestVectors.separators("engine-basic.tsv"))
    }
}
