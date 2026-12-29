package io.github.svijaykoushik.exact

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Renders the icon layers (108 dp canvas, 4 px per dp) and checks the safe zone and the monochrome openings. */
@RunWith(AndroidJUnit4::class)
class BrandingRenderTest {
    private val px = 4
    private val size = 108 * px

    private fun render(drawableId: Int): Bitmap {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val d = checkNotNull(ContextCompat.getDrawable(context, drawableId))
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also {
            d.setBounds(0, 0, size, size)
            d.draw(Canvas(it))
        }
    }

    private fun alphaAt(b: Bitmap, xDp: Float, yDp: Float) = b.getPixel((xDp * px).toInt(), (yDp * px).toInt()) ushr 24

    private fun assertInsideSafeZone(b: Bitmap, name: String) {
        val radius = 33f * px // 66 dp safe zone
        var visible = 0
        for (y in 0 until size) for (x in 0 until size) {
            if ((b.getPixel(x, y) ushr 24) > 0) {
                visible++
                assertTrue("$name: pixel ($x,$y) is outside the safe zone", hypot(x - size / 2f, y - size / 2f) <= radius)
            }
        }
        assertTrue("$name draws something", visible > 0)
    }

    @Test fun foregroundStaysInsideTheSafeZone() {
        assertInsideSafeZone(render(R.drawable.ic_launcher_foreground), "foreground")
    }

    @Test fun monochromeStaysInsideTheSafeZone() {
        assertInsideSafeZone(render(R.drawable.ic_launcher_monochrome), "monochrome")
    }

    @Test fun splashIconStaysInsideTheSafeZone() {
        assertInsideSafeZone(render(R.drawable.ic_splash), "splash")
    }

    @Test fun monochromeHasOpeningsForTheDisplayAndTheKeys() {
        val b = render(R.drawable.ic_launcher_monochrome)
        assertEquals("body", 255, alphaAt(b, 54f, 31f))        // solid body above the display
        assertEquals("display opening", 0, alphaAt(b, 54f, 44f))
        assertEquals("first key opening", 0, alphaAt(b, 44f, 57.5f))
        assertEquals("equals key opening", 0, alphaAt(b, 64f, 77.5f))
        assertEquals("gap between keys is solid", 255, alphaAt(b, 49f, 57.5f))
    }

    @Test fun foregroundIsBodyDisplayAndKeys() {
        val b = render(R.drawable.ic_launcher_foreground)
        fun rgb(x: Float, y: Float) = b.getPixel((x * px).toInt(), (y * px).toInt()) and 0xFFFFFF
        assertEquals("body dark", 0x3B3128, rgb(54f, 31f))
        assertEquals("display terracotta", 0xBC5E45, rgb(54f, 44f))
        assertEquals("key cream", 0xE5DECE, rgb(44f, 57.5f))
        assertEquals("equals terracotta", 0xBC5E45, rgb(64f, 77.5f))
    }
}
