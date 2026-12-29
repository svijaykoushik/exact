package io.github.svijaykoushik.exact

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/**
 * Checks that [io.github.svijaykoushik.exact.design.ActionChip] draws press feedback only inside its rounded surface
 * while keeping its 48 dp touch target (spec: calculator-design-system, press feedback stays in the drawn shape).
 */
@RunWith(AndroidJUnit4::class)
class ChipPressTest {
    @get:Rule(order = 0) val timeout: TestRule = Timeout.seconds(60)
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun heldChipLeavesTouchMarginOutsideDrawnSurfaceUnchanged() {
        pickMode(rule, "standard")
        rule.waitForIdle()

        val chip = rule.onNodeWithTag("key-Square")
        val rest = chip.captureToImage().asAndroidBitmap()
        val marginPx = with(rule.density) { 4.dp.toPx().toInt() }.coerceAtLeast(1)

        chip.performTouchInput { down(center) }
        // Inside a horizontalScroll, clickable waits TapTimeout (100 ms) on the Compose clock before emitting
        // PressInteraction.Press; Android's RippleDrawable then expands on wall-clock time.
        rule.mainClock.advanceTimeBy(150)
        rule.waitForIdle()
        Thread.sleep(300)
        val held = chip.captureToImage().asAndroidBitmap()
        chip.performTouchInput { up() }
        rule.waitForIdle()

        assertEquals(rest.width, held.width)
        assertEquals(rest.height, held.height)

        var changedInside = 0
        for (y in 0 until rest.height) {
            val inOutsideMargin = y < marginPx || y >= rest.height - marginPx
            for (x in 0 until rest.width) {
                val before = rest.getPixel(x, y)
                val after = held.getPixel(x, y)
                if (inOutsideMargin) {
                    assertEquals(
                        "Pixel ($x, $y) outside drawn chip changed while held",
                        before,
                        after,
                    )
                } else if (before != after) {
                    changedInside++
                }
            }
        }
        assertNotEquals("Expected press feedback inside the drawn chip", 0, changedInside)
    }

    @Test fun tapAboveDrawnChipInsideTouchTargetActivatesChip() {
        pickMode(rule, "standard")
        rule.waitForIdle()
        rule.onNodeWithTag("key-Clear").performClick()
        rule.onNodeWithTag("key-Three").performClick()

        val chip = rule.onNodeWithTag("key-Square")
        val topMarginOffset = with(rule.density) { Offset(chip.fetchSemanticsNode().boundsInRoot.width / 2f, 2.dp.toPx()) }
        chip.performTouchInput { click(topMarginOffset) }
        rule.waitForIdle()

        val display = rule.onNodeWithTag("display").fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString()
        assertEquals("Display is 9, expression sqr(3)", display)
    }
}
