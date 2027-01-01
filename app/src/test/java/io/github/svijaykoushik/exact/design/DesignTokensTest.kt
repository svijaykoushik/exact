package io.github.svijaykoushik.exact.design

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import io.github.svijaykoushik.designsystem.theme.DarkEvenColors
import io.github.svijaykoushik.designsystem.theme.EvenColors
import io.github.svijaykoushik.designsystem.theme.EvenDarkColorScheme
import io.github.svijaykoushik.designsystem.theme.EvenLightColorScheme
import io.github.svijaykoushik.designsystem.theme.LightEvenColors
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignTokensTest {
    private val themes: List<Triple<String, ColorScheme, EvenColors>> = listOf(
        Triple("light", EvenLightColorScheme, LightEvenColors),
        Triple("dark", EvenDarkColorScheme, DarkEvenColors),
    )

    @Test fun contrastRatioMatchesKnownValues() {
        assertEquals(21.0, contrastRatio(Color.Black, Color.White), 1e-9)
        assertEquals(1.0, contrastRatio(Color.White, Color.White), 1e-9)
        // 767676 on white is the textbook 4.54:1
        assertEquals(4.54, contrastRatio(Color(0xFF767676), Color.White), 0.01)
    }

    @Test fun everyRoleIsReadableInBothThemes() {
        val failures = ArrayList<String>()
        for ((name, scheme, even) in themes) {
            for (role in KeyRole.values()) for (selected in listOf(false, true)) {
                val c = keyColors(role, scheme, even, selected)
                val ratio = contrastRatio(c.content, c.container)
                if (ratio < 4.5) failures += "$name $role selected=$selected: %.2f".format(ratio)
            }
            // the display: ink on the background, and the muted expression line
            val bg = scheme.background
            if (contrastRatio(even.ink, bg) < 4.5) failures += "$name display ink"
            if (contrastRatio(even.inkMuted, bg) < 4.5) failures += "$name expression line %.2f".format(contrastRatio(even.inkMuted, bg))
        }
        assertTrue("below 4.5:1: $failures", failures.isEmpty())
    }

    @Test fun operatorsUseThePrimaryColors() {
        for ((_, scheme, even) in themes) {
            val c = keyColors(KeyRole.Operator, scheme, even)
            assertEquals(scheme.primary, c.container)
            assertEquals(scheme.onPrimary, c.content)
        }
    }

    @Test fun pendingOperatorIsShownSelected() {
        for ((_, scheme, even) in themes) {
            val normal = keyColors(KeyRole.Operator, scheme, even)
            val selected = keyColors(KeyRole.Operator, scheme, even, selected = true)
            assertNotEquals(normal.container, selected.container)
            assertEquals(scheme.primary, selected.border)
        }
    }

    @Test fun actionRolesUseThePrimaryColors() {
        for ((_, scheme, even) in themes) {
            for (role in listOf(KeyRole.Operator, KeyRole.Equals)) {
                val c = keyColors(role, scheme, even)
                assertEquals(scheme.primary, c.container)
                assertEquals(scheme.onPrimary, c.content)
            }
        }
    }

    @Test fun clearAndMemoryMatchFunctionColors() {
        for ((_, scheme, even) in themes) {
            val fn = keyColors(KeyRole.Function, scheme, even)
            assertEquals(fn, keyColors(KeyRole.Clear, scheme, even))
            assertEquals(fn, keyColors(KeyRole.Memory, scheme, even))
        }
    }

    @Test fun nothingIsTransparent() {
        for ((_, scheme, even) in themes) for (role in KeyRole.values()) for (selected in listOf(false, true)) {
            val c = keyColors(role, scheme, even, selected)
            assertEquals(1f, c.container.alpha, 0f)
            assertEquals(1f, c.content.alpha, 0f)
        }
    }

    @Test fun sourcesHaveNoColorLiterals() {
        val root = File("src/main/java")
        assertTrue("run from the app module directory: ${File(".").absolutePath}", root.isDirectory)
        val literal = Regex("""Color\(\s*0[xX]""")
        val offenders = root.walkTopDown().filter { it.extension == "kt" }
            .filter { f -> f.readLines().any { literal.containsMatchIn(it) } }.map { it.path }.toList()
        assertTrue("color literals in $offenders", offenders.isEmpty())
    }

    @Test fun keySizesAreAtLeast48dp() {
        assertTrue(CalcDimens.KeyMinSize.value >= 48f)
        assertTrue(CalcDimens.KeyHeight.value >= 48f)
    }

    @Test fun setAndUnsetBitsDifferInBothThemes() {
        val failures = ArrayList<String>()
        for ((name, scheme, even) in themes) {
            val on = keyColors(KeyRole.Toggle, scheme, even, selected = true)
            val off = keyColors(KeyRole.Toggle, scheme, even, selected = false)
            val containers = contrastRatio(on.container, off.container)
            // the border of the set bit (primary) is part of the difference a user sees
            val border = contrastRatio(on.border!!, off.container)
            if (containers < 3.0 && border < 3.0) failures += "$name containers %.2f border %.2f".format(containers, border)
            if (contrastRatio(on.content, on.container) < 4.5) failures += "$name set text"
            if (contrastRatio(off.content, off.container) < 4.5) failures += "$name unset text"
        }
        assertTrue("set and unset bits too alike: $failures", failures.isEmpty())
    }

    @Test fun bitTogglesKeepA48dpTouchHeight() {
        assertTrue(CalcDimens.BitHeight.value >= 48f)
        assertTrue(CalcDimens.BitWidth.value in 40f..CalcDimens.KeyMinSize.value)
    }

    @Test fun converterFieldTextIsReadableOnTheFieldCardInBothThemes() {
        // the converter fields are Even `card` surfaces with `ink` values and `inkMuted` unit names (ConverterScreen)
        val failures = ArrayList<String>()
        for ((name, _, even) in themes) {
            if (contrastRatio(even.ink, even.card) < 4.5) failures += "$name value %.2f".format(contrastRatio(even.ink, even.card))
            if (contrastRatio(even.inkMuted, even.card) < 4.5) failures += "$name unit name %.2f".format(contrastRatio(even.inkMuted, even.card))
        }
        assertTrue("converter field text below 4.5:1: $failures", failures.isEmpty())
    }
}
