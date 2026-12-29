package io.github.svijaykoushik.exact.calccore.paste

import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Replays `testdata/paste-cases.tsv`: expectations derived by hand from the C# source (see the file header). */
class PasteCasesTest {
    private val settings = mapOf(
        "en" to LocalizationSettings(),
        "de" to LocalizationSettings(LocaleData(resolvedName = "de-DE", decimalSeparator = ',', groupSeparator = '.')),
        "ar" to LocalizationSettings(LocaleData(resolvedName = "ar-AE", digits = (0..9).map { '\u0660' + it }, decimalSeparator = '\u066B', groupSeparator = '\u066C')),
    )

    private fun unescape(s: String) = s.replace("\\r", "\r").replace("\\n", "\n").replace("\\t", "\t").replace("\\\\", "\\")

    @Test fun everyCase() {
        val failures = ArrayList<String>()
        var n = 0
        for (line in File(System.getProperty("testdata.dir"), "paste-cases.tsv").readText(Charsets.UTF_8).split("\n")) {
            if (line.isEmpty() || line.startsWith("#")) continue
            val c = line.split("\t")
            check(c.size == 9) { "bad line: $line" }
            val input = unescape(c[6])
            val mode = ViewMode.valueOf(c[1])
            val group = if (c[2] == "-") CopyPasteValidator.groupTypeOf(mode) else CategoryGroupType.valueOf(c[2])
            val got = CopyPasteValidator.validatePasteExpression(input, mode, group, NumberBase.valueOf(c[3]), BitLength.valueOf(c[4]), settings.getValue(c[5]))
            val want = if (c[7] == "accept") input else "NoOp"
            n++
            if (got != want) failures.add("${c[0]} '${c[6]}' ${c[1]}/${c[3]}/${c[4]}: got '$got', want '$want' (${c[8]})")
        }
        assertTrue("$n cases; ${failures.size} differ:\n" + failures.joinToString("\n"), failures.isEmpty() && n > 100)
    }

    @Test fun anUnknownBaseOrBitLengthInProgrammerModeIsRejectedByTheLimits() {
        assertThrows(IllegalArgumentException::class.java) {
            CopyPasteValidator.getMaxOperandLengthAndValue(ViewMode.Programmer, CategoryGroupType.Calculator, NumberBase.Unknown, BitLength.Byte)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CopyPasteValidator.getMaxOperandLengthAndValue(ViewMode.Programmer, CategoryGroupType.Calculator, NumberBase.Hex, BitLength.Unknown)
        }
    }

    @Test fun theGroupTypeOfEveryMode() {
        for (m in ViewMode.values()) {
            val want = when (m) {
                ViewMode.None -> CategoryGroupType.None
                ViewMode.Standard, ViewMode.Scientific, ViewMode.Graphing, ViewMode.Programmer, ViewMode.Date -> CategoryGroupType.Calculator
                else -> CategoryGroupType.Converter
            }
            assertEquals(m.toString(), want, CopyPasteValidator.groupTypeOf(m))
        }
    }

    private val cp = CopyPasteValidator

    @Test fun errorMessageIsTheMarkerOnly() {
        assertTrue(cp.isErrorMessage("NoOp"))
        assertTrue(!cp.isErrorMessage("noop"))
        assertTrue(!cp.isErrorMessage("1"))
    }

    @Test fun tryOperandToULLEdgeCases() {
        assertEquals(null, cp.tryOperandToULL("", NumberBase.Dec))
        assertEquals(null, cp.tryOperandToULL("  ", NumberBase.Dec))
        assertEquals(0UL, cp.tryOperandToULL("0", NumberBase.Hex))
        assertEquals(12UL, cp.tryOperandToULL(" 12", NumberBase.Dec))
        assertEquals(12UL, cp.tryOperandToULL("\u00A012", NumberBase.Dec))
        assertEquals(12UL, cp.tryOperandToULL("\u000B12", NumberBase.Dec))
        assertEquals(12UL, cp.tryOperandToULL("\u008512", NumberBase.Dec))
        assertEquals(12UL, cp.tryOperandToULL("\u200912", NumberBase.Dec))
        assertEquals(161UL, cp.tryOperandToULL("0A1", NumberBase.Hex)) // A is not a prefix
        assertEquals(0UL, cp.tryOperandToULL("0x5", NumberBase.Dec)) // x is a hex prefix only in base 16
        assertEquals(5UL, cp.tryOperandToULL("0n5", NumberBase.Dec))
        assertEquals(3UL, cp.tryOperandToULL("0b11", NumberBase.Bin))
        assertEquals(3UL, cp.tryOperandToULL("0y11", NumberBase.Bin))
        assertEquals(3UL, cp.tryOperandToULL("0B11", NumberBase.Bin))
        assertEquals(177UL, cp.tryOperandToULL("0B1", NumberBase.Hex)) // B is a digit in base 16, not a prefix
        assertEquals(15UL, cp.tryOperandToULL("0o17", NumberBase.Oct))
        assertEquals(15UL, cp.tryOperandToULL("0t17", NumberBase.Oct))
        assertEquals(255UL, cp.tryOperandToULL("0xff", NumberBase.Hex))
    }

    @Test fun operandLengthEdgeCases() {
        assertEquals(0L, cp.standardScientificOperandLength("e5"))
        assertEquals(0L, cp.programmerOperandLength("b", NumberBase.Bin))
        assertEquals(0L, cp.programmerOperandLength("H", NumberBase.Hex))
        assertEquals(0L, cp.programmerOperandLength("0x", NumberBase.Hex))
        assertEquals(0L, cp.programmerOperandLength("UL", NumberBase.Dec))
        assertEquals(0L, cp.programmerOperandLength("L", NumberBase.Dec))
        assertEquals(1L, cp.programmerOperandLength("5u", NumberBase.Dec))
        assertEquals(1L, cp.programmerOperandLength("5ull", NumberBase.Dec))
        assertEquals(1L, cp.programmerOperandLength("5ll", NumberBase.Dec))
    }
}
