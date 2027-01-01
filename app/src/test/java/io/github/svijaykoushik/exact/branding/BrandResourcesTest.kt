package io.github.svijaykoushik.exact.branding

import androidx.compose.ui.graphics.Color
import io.github.svijaykoushik.exact.design.contrastRatio
import io.github.svijaykoushik.designsystem.theme.EvenDarkColorScheme
import io.github.svijaykoushik.designsystem.theme.EvenLightColorScheme
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element

/** Resource-level checks of the launcher icon, the splash screen and the window background. */
class BrandResourcesTest {
    private val res = File("src/main/res")

    private fun xml(path: String): Document =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(res, path))

    private fun colorsIn(path: String): Map<String, Int> {
        val nodes = xml(path).getElementsByTagName("color")
        return (0 until nodes.length).associate {
            val e = nodes.item(it) as Element
            e.getAttribute("name") to hex(e.textContent.trim())
        }
    }

    private fun hex(s: String): Int {
        require(Regex("#[0-9A-Fa-f]{6}").matches(s)) { "unexpected colour literal $s" }
        return 0xFF000000.toInt() or s.substring(1).toLong(16).toInt()
    }

    private val palette: Map<String, Int> get() = colorsIn("values/colors_brand.xml")

    private fun color(argb: Int) = Color(argb)

    /** Every fill colour of a vector, resolved through @color/ to a palette entry. */
    private fun fills(path: String): List<Pair<String, Int>> {
        val paths = xml(path).getElementsByTagName("path")
        return (0 until paths.length).map {
            val ref = (paths.item(it) as Element).getAttribute("android:fillColor")
            require(ref.startsWith("@color/brand_")) { "$path uses $ref, not a palette colour" }
            val name = ref.removePrefix("@color/")
            name to checkNotNull(palette[name]) { "$name missing from colors_brand.xml" }
        }
    }

    @Test fun paletteIsThreeColoursSampledFromTheReference() {
        assertEquals(
            mapOf("brand_cream" to hex("#E5DECE"), "brand_terracotta" to hex("#BC5E45"), "brand_dark" to hex("#3B3128")),
            palette,
        )
    }

    @Test fun brandDrawablesUseOnlyPaletteColours() {
        for (f in listOf(
            "drawable/ic_launcher_foreground.xml", "drawable/ic_launcher_monochrome.xml",
            "drawable/ic_splash.xml", "drawable-night/ic_splash.xml",
        )) assertTrue(f, fills(f).isNotEmpty())
        // the adaptive icon background is a palette colour too
        for (n in listOf("ic_launcher", "ic_launcher_round")) {
            val bg = (xml("mipmap-anydpi/$n.xml").getElementsByTagName("background").item(0) as Element).getAttribute("android:drawable")
            assertTrue(bg, bg.startsWith("@color/brand_"))
        }
    }

    @Test fun iconAndRoundIconDeclareAllThreeLayers() {
        for (n in listOf("ic_launcher", "ic_launcher_round")) {
            val d = xml("mipmap-anydpi/$n.xml")
            assertEquals("adaptive-icon", d.documentElement.tagName)
            for (layer in listOf("background", "foreground", "monochrome")) {
                assertEquals("$n $layer", 1, d.getElementsByTagName(layer).length)
            }
        }
    }

    @Test fun manifestUsesTheIconsAndTheStartingTheme() {
        val app = xml("../AndroidManifest.xml").getElementsByTagName("application").item(0) as Element
        assertEquals("@mipmap/ic_launcher", app.getAttribute("android:icon"))
        assertEquals("@mipmap/ic_launcher_round", app.getAttribute("android:roundIcon"))
        assertEquals("@style/Theme.Calculator.Starting", app.getAttribute("android:theme"))
    }

    @Test fun silhouetteBodyHasContrastAgainstItsBackground() {
        val p = palette
        val body = mapOf("icon" to "drawable/ic_launcher_foreground.xml", "splash light" to "drawable/ic_splash.xml", "splash dark" to "drawable-night/ic_splash.xml")
        val bg = mapOf("icon" to "brand_cream", "splash light" to "brand_cream", "splash dark" to "brand_dark")
        for ((name, file) in body) {
            val bodyColor = color(fills(file).first().second)
            val ratio = contrastRatio(bodyColor, color(p.getValue(bg.getValue(name))))
            assertTrue("$name body vs background: %.2f".format(ratio), ratio >= 3.0)
        }
    }

    @Test fun splashBackgroundsMatchTheThemes() {
        assertEquals("@color/brand_cream", themeItem("values/themes.xml", "Theme.Calculator.Starting", "windowSplashScreenBackground"))
        assertEquals("@color/brand_dark", themeItem("values-night/themes.xml", "Theme.Calculator.Starting", "windowSplashScreenBackground"))
        for (f in listOf("values/themes.xml", "values-night/themes.xml")) {
            assertEquals("@style/Theme.Calculator", themeItem(f, "Theme.Calculator.Starting", "postSplashScreenTheme"))
        }
    }

    private fun themeItem(file: String, style: String, item: String): String {
        val styles = xml(file).getElementsByTagName("style")
        val s = (0 until styles.length).map { styles.item(it) as Element }.first { it.getAttribute("name") == style }
        val items = s.getElementsByTagName("item")
        return (0 until items.length).map { items.item(it) as Element }.first { it.getAttribute("name") == item }.textContent.trim()
    }

    @Test fun windowBackgroundEqualsTheDesignSystemBackground() {
        fun argb(c: Color) = (c.value shr 32).toInt() or 0xFF000000.toInt()
        assertEquals(argb(EvenLightColorScheme.background), colorsIn("values/colors_window.xml").getValue("window_background"))
        assertEquals(argb(EvenDarkColorScheme.background), colorsIn("values-night/colors_window.xml").getValue("window_background"))
    }
}
