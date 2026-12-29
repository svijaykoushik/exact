package io.github.svijaykoushik.exact

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/**
 * Taps between keys and on the corners of keys (spec: calculator-design-system, no dead areas in keypad grids).
 * Every point is worked out from the centres of neighbouring keys, so it does not depend on how large the touch
 * area of a key is.
 */
@RunWith(AndroidJUnit4::class)
class KeypadTouchAreaTest {
    @get:Rule(order = 0) val timeout: TestRule = Timeout.seconds(60)
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    private fun node(tag: String) = rule.onNodeWithTag(tag)
    private fun bounds(tag: String): Rect = node(tag).fetchSemanticsNode().boundsInRoot
    private fun centre(tag: String) = bounds(tag).center
    private fun dp(value: Int) = with(rule.density) { value.dp.toPx() }

    /** Taps [point], given in the coordinates of the window [anchor] is in. */
    private fun tapAt(anchor: String, point: Offset) {
        val origin = bounds(anchor).topLeft
        node(anchor).performTouchInput { click(point - origin) }
        rule.waitForIdle()
    }

    /** The point in the gap between two neighbouring keys, 2 dp from its middle towards [near]. */
    private fun gapBeside(near: String, far: String): Offset {
        val a = centre(near)
        val b = centre(far)
        val towards = (a - b) / (a - b).getDistance()
        return (a + b) / 2f + towards * dp(2)
    }

    /** The point 1 dp inside the top left corner of the rectangle the key is drawn in. */
    private fun corner(tag: String, right: String, below: String): Offset {
        val c = centre(tag)
        val width = centre(right).x - c.x - dp(8)
        val height = centre(below).y - c.y - dp(8)
        return c - Offset(width / 2 - dp(1), height / 2 - dp(1))
    }

    private fun shows(tag: String, text: String) = assertEquals(text, description(tag))

    private fun description(tag: String) =
        node(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString()

    /** Scrolls [tag] into view; on a screen where everything fits there is nothing to scroll. */
    private fun scrollTo(tag: String) {
        val scrollable = rule.onAllNodes(hasScrollAction() and hasAnyDescendant(hasTestTag(tag))).fetchSemanticsNodes()
        if (scrollable.isNotEmpty()) node(tag).performScrollTo()
    }

    private fun clear() {
        if (rule.onAllNodes(hasTestTag("key-ClearEntry")).fetchSemanticsNodes().isNotEmpty()) node("key-ClearEntry").performClick()
        node("key-Clear").performClick()
    }


    private fun open(mode: String) {
        pickMode(rule, mode)
        rule.waitForIdle()
        if (mode != "converter") clear()
    }

    private fun face(tag: String) = rule.onNodeWithTag("$tag-face", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Test fun keysAreStillDrawnEightDpApartAndAtLeast48dp() {
        open("standard")
        val seven = face("key-Seven")
        val eight = face("key-Eight")
        val four = face("key-Four")
        assertEquals(dp(8), eight.left - seven.right, 1f)
        assertEquals(dp(8), four.top - seven.bottom, 1f)
        for (key in listOf(seven, eight, four)) {
            assertTrue(key.width >= dp(48) - 1f)
            assertTrue(key.height >= dp(48) - 1f)
        }
    }

    @Test fun standardCornerTapPressesTheKey() {
        open("standard")
        tapAt("key-Seven", corner("key-Seven", right = "key-Eight", below = "key-Four"))
        shows("display", "Display is 7")
    }

    @Test fun standardHorizontalGapTapPressesTheNearerKey() {
        open("standard")
        tapAt("key-Seven", gapBeside("key-Seven", "key-Eight"))
        tapAt("key-Eight", gapBeside("key-Eight", "key-Seven"))
        shows("display", "Display is 78")
    }

    @Test fun standardVerticalGapTapPressesTheNearerKey() {
        open("standard")
        tapAt("key-Seven", gapBeside("key-Seven", "key-Four"))
        tapAt("key-Four", gapBeside("key-Four", "key-Seven"))
        shows("display", "Display is 74")
    }

    @Test fun driftingPressIsNotLost() {
        open("standard")
        node("key-Seven").performTouchInput {
            down(center)
            repeat(4) { moveBy(Offset(0f, 3.dp.toPx())) }
            up()
        }
        shows("display", "Display is 7")
    }

    @Test fun scientificGapAndCornerTapsPressKeys() {
        open("scientific")
        tapAt("key-Seven", gapBeside("key-Seven", "key-Eight"))
        tapAt("key-Four", gapBeside("key-Four", "key-Seven"))
        tapAt("key-Eight", corner("key-Eight", right = "key-Nine", below = "key-Five"))
        shows("display", "Display is 748")
        open("standard")
    }

    @Test fun flyoutGapTapPressesTheKey() {
        open("scientific")
        node("key-Three").performClick()
        node("key-Decimal").performClick()
        node("key-Seven").performClick()
        node("flyout-function").performClick()
        tapAt("key-Floor", gapBeside("key-Floor", "key-Ceil"))
        shows("display", "Display is 3, expression floor(3.7)")
        open("standard")
    }

    @Test fun programmerGapTapPressesTheKeyAndADisabledCellDoesNothing() {
        open("programmer")
        scrollTo("key-Zero")
        tapAt("key-Seven", gapBeside("key-Seven", "key-Eight"))
        shows("display", "Display is 7")
        // HexA is disabled in decimal; Clear Entry is its neighbour
        tapAt("key-HexA", gapBeside("key-HexA", "key-ClearEntry"))
        shows("display", "Display is 7")
        tapAt("key-ClearEntry", gapBeside("key-ClearEntry", "key-HexA"))
        shows("display", "Display is 0")
        open("standard")
    }

    @Test fun converterGapTapsPressKeys() {
        open("converter")
        node("converter-key-Clear").performClick()
        scrollTo("converter-key-Zero")
        tapAt("converter-key-Seven", gapBeside("converter-key-Seven", "converter-key-Eight"))
        tapAt("converter-key-Four", gapBeside("converter-key-Four", "converter-key-Seven"))
        node("converter-from").assertContentDescriptionContains("From, 74 ", substring = true)
        // the swap key is as wide as two keys: tap the gap just right of the zero key, on the swap side
        val zero = centre("converter-key-Zero")
        val pitch = centre("converter-key-Nine").x - centre("converter-key-Eight").x
        val before = description("converter-from")
        tapAt("converter-swap", Offset(zero.x + pitch / 2 + dp(2), zero.y))
        assertEquals(false, before == description("converter-from"))
        node("converter-key-Clear").performClick()
        open("standard")
    }

    @Test fun scientificMemoryRowGapTapAndDisabledMr() {
        open("scientific")
        // Clear any leftover memory first.
        if (node("mc").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Disabled) == null) {
            node("mc").performClick()
        }
        node("key-Five").performClick()
        // Memory is empty: tapping disabled MR (and its gap) must not change the display.
        tapAt("mr", centre("mr"))
        tapAt("mr", gapBeside("mr", "mc"))
        shows("display", "Display is 5")

        // Tap in the gap between MS and M-, nearer MS, to store 5.
        tapAt("ms", gapBeside("ms", "mminus"))
        clear()
        shows("display", "Display is 0")

        // Recall from memory via MR.
        node("mr").performClick()
        shows("display", "Display is 5")

        node("mc").performClick()
        open("standard")
    }

    @Test fun programmerMemoryRowGapTapAndDisabledMr() {
        open("programmer")
        scrollTo("key-Zero")
        if (node("mc").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Disabled) == null) {
            node("mc").performClick()
        }
        node("key-Five").performClick()
        tapAt("mr", centre("mr"))
        tapAt("mr", gapBeside("mr", "mc"))
        shows("display", "Display is 5")

        tapAt("ms", gapBeside("ms", "mminus"))
        clear()
        shows("display", "Display is 0")

        node("mr").performClick()
        shows("display", "Display is 5")

        node("mc").performClick()
        open("standard")
    }
}
