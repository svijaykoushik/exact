package io.github.svijaykoushik.exact

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.svijaykoushik.exact.calccore.session.CalculatorSession
import io.github.svijaykoushik.exact.calccore.session.SessionMode
import io.github.svijaykoushik.exact.shell.CalculatorScreen
import io.github.svijaykoushik.exact.shell.CalculatorViewModel
import io.github.svijaykoushik.exact.shell.ModeStore
import io.github.svijaykoushik.designsystem.theme.EvenTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.rules.Timeout
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalculatorFlowTest {
    @get:Rule(order = 0) val timeout: TestRule = Timeout.seconds(30)
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    private fun key(name: String) = rule.onNodeWithTag("key-$name")
    private fun tap(vararg names: String) = names.forEach { key(it).performClick() }
    private fun display() = rule.onNodeWithTag("display")

    private fun resetToStandard() {
        pickMode(rule, "standard")
        if (rule.onAllNodesWithTag("key-ClearEntry").fetchSemanticsNodes().isNotEmpty()) tap("ClearEntry")
        tap("Clear")
        rule.onNodeWithTag("mc").performScrollTo().performClick()
    }

    @Test fun twoPlusThreeIsFive() {
        resetToStandard()
        tap("Two", "Add", "Three", "Equals")
        display().assertContentDescriptionContains("Display is 5", substring = true)
    }

    @Test fun pendingOperatorIsSelected() {
        resetToStandard()
        tap("Two", "Add")
        rule.onNodeWithTag("key-Add").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        rule.onNodeWithTag("key-Subtract").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
    }

    @Test fun memoryStoreAndList() {
        resetToStandard()
        tap("Five")
        rule.onNodeWithTag("ms").performScrollTo().performClick()
        tap("Clear")
        rule.onNodeWithTag("memory-list").performScrollTo().performClick()
        rule.onNodeWithTag("memory-item-0").assertIsDisplayed()
    }

    @Test fun historyListAndSelect() {
        resetToStandard()
        tap("Two", "Add", "Three", "Equals", "Nine")
        rule.onNodeWithTag("history-button").performClick()
        rule.onNodeWithTag("history-item-0").performClick()
        display().assertContentDescriptionContains("Display is 5", substring = true)
    }

    @Test fun drawerOpensLicenses() {
        resetToStandard()
        openDrawer(rule)
        rule.onNodeWithTag("drawer-licenses").performClick()
        rule.onNodeWithText("derived from Microsoft Calculator", substring = true).assertExists()
        rule.onNodeWithText("Back").performClick()
    }

    @Test fun drawerListsTheModesAndMarksTheCurrentOne() {
        resetToStandard()
        openDrawer(rule)
        for (mode in listOf("standard", "scientific", "programmer", "converter")) rule.onNodeWithTag("mode-$mode").assertIsDisplayed()
        rule.onNodeWithTag("mode-standard").assertIsSelected()
        rule.onNodeWithTag("mode-scientific").assertIsNotSelected()
        rule.onNodeWithTag("drawer-programmer-beta", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("mode-date-coming-soon").assertIsDisplayed().assertHasNoClickAction()
        rule.onNodeWithTag("mode-currency-coming-soon").assertIsDisplayed().assertHasNoClickAction()
        rule.onNodeWithTag("drawer-licenses").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("drawer-github").performScrollTo().assertIsDisplayed().assertHasClickAction()
    }

    @Test fun programmerTopBarShowsBetaBadge() {
        resetToStandard()
        pickMode(rule, "programmer")
        rule.onNodeWithTag("mode-title").assertTextContains("Programmer")
        rule.onNodeWithTag("top-bar-beta").assertIsDisplayed()
    }

    @Test fun pickingAModeClosesTheDrawerAndTitlesTheTopBar() {
        resetToStandard()
        pickMode(rule, "scientific")
        rule.onNodeWithTag("mode-scientific").assertIsNotDisplayed()
        rule.onNodeWithTag("mode-title").assertTextContains("Scientific")
        rule.onNodeWithTag("mode-title").assertIsDisplayed()
    }

    @Test fun backClosesTheDrawerAndStaysOnTheMode() {
        resetToStandard()
        openDrawer(rule)
        rule.onNodeWithTag("mode-standard").assertIsDisplayed()
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag("mode-standard").assertIsNotDisplayed()
        rule.onNodeWithTag("mode-title").assertTextContains("Standard")
    }

    @Test fun historyItemCanBeDeleted() {
        resetToStandard()
        tap("Two", "Add", "Three", "Equals")
        rule.onNodeWithTag("history-button").performClick()
        rule.onNodeWithTag("history-item-0").assertExists()
        rule.onNodeWithContentDescription("Delete history item").performClick()
        rule.onNodeWithTag("history-item-0").assertDoesNotExist()
    }

    private fun setClipboard(text: String) {
        rule.runOnUiThread {
            val cm = rule.activity.getSystemService(android.content.ClipboardManager::class.java)
            cm.setPrimaryClip(android.content.ClipData.newPlainText("test", text))
        }
    }

    @Test fun pasteOfANumberExpressionIsAccepted() {
        resetToStandard()
        setClipboard("12+3")
        display().performTouchInput { longClick() }
        rule.onNodeWithText("Paste").performClick()
        rule.waitUntil(3000) {
            rule.onAllNodesWithTag("display").fetchSemanticsNodes().firstOrNull()
                ?.config?.getOrNull(SemanticsProperties.ContentDescription)?.any { it.contains("Display is 3") } == true
        }
    }

    @Test fun pasteOfTextIsRejectedWithAMessage() {
        resetToStandard()
        setClipboard("abc")
        display().performTouchInput { longClick() }
        rule.onNodeWithText("Paste").performClick()
        rule.waitUntil(3000) { rule.onAllNodesWithText("Invalid input", substring = true).fetchSemanticsNodes().isNotEmpty() }
        // the display shows the error as upstream does, and the snackbar says so too
        display().assertContentDescriptionContains("Invalid input", substring = true)
        tap("Clear")
    }

    @Test fun trigonometryFlyoutDispatchesTrigAndHyp() {
        pickMode(rule, "scientific")
        rule.onNodeWithTag("flyout-trig").assertIsDisplayed().performClick()
        rule.onNodeWithTag("key-Sin").assertIsDisplayed()
        rule.onNodeWithTag("toggle-hyp").performClick()
        rule.onNodeWithTag("key-Sinh").assertIsDisplayed()
        rule.onNodeWithTag("toggle-hyp").performClick()
        rule.onNodeWithTag("key-Sin").performClick()
        display().assertContentDescriptionContains("Display is 0", substring = true)
        tap("Nine", "Zero")
        rule.onNodeWithTag("flyout-trig").performClick()
        rule.onNodeWithTag("key-Sin").performClick()
        display().assertContentDescriptionContains("Display is 1", substring = true)
        tap("Clear")
        resetToStandard()
    }

    @Test fun functionFlyoutDispatchesFloorAndAngleBarCycles() {
        pickMode(rule, "scientific")
        rule.onNodeWithTag("scientific-angle-bar").assertIsDisplayed()
        rule.onNodeWithTag("angle").assertIsDisplayed().performClick()
        rule.onNodeWithTag("angle").assertContentDescriptionContains("RAD", substring = true)
        rule.onNodeWithTag("angle").performClick()
        rule.onNodeWithTag("angle").assertContentDescriptionContains("GRAD", substring = true)
        rule.onNodeWithTag("angle").performClick()
        rule.onNodeWithTag("angle").assertContentDescriptionContains("DEG", substring = true)

        tap("Three", "Decimal", "Seven")
        rule.onNodeWithTag("flyout-function").assertIsDisplayed().performClick()
        rule.onNodeWithTag("key-Floor").assertIsDisplayed().performClick()
        display().assertContentDescriptionContains("Display is 3", substring = true)
        tap("Clear")
        resetToStandard()
    }

    @Test fun scientificOg5x7GridAndSecondToggle() {
        pickMode(rule, "scientific")
        key("Mod").assertIsDisplayed()
        key("Percent").assertDoesNotExist()
        tap("One", "Seven", "Mod", "Five", "Equals")
        display().assertContentDescriptionContains("Display is 2", substring = true)
        tap("Clear")

        rule.onNodeWithTag("toggle-second").performClick()
        key("Cube").assertIsDisplayed()
        key("CubeRoot").assertIsDisplayed()
        key("YRoot").assertIsDisplayed()
        key("TwoPowerX").assertIsDisplayed()
        key("LogBaseY").assertIsDisplayed()
        key("EPowerX").assertIsDisplayed()
        rule.onNodeWithTag("toggle-second").performClick()
        resetToStandard()
    }

    @Test fun modeSwitchShowsScientificKeys() {
        resetToStandard()
        rule.onNodeWithTag("toggle-second").assertDoesNotExist()
        rule.onNodeWithTag("key-Percent").assertExists()
        pickMode(rule, "scientific")
        rule.onNodeWithTag("toggle-second").assertIsDisplayed()
        rule.onNodeWithTag("key-Mod").assertIsDisplayed()
        rule.onNodeWithTag("key-Percent").assertDoesNotExist()
        resetToStandard()
    }

    @Test fun calculationSurvivesRecreate() {
        resetToStandard()
        tap("One", "Two", "Add", "Three")
        rule.activityRule.scenario.recreate()
        display().assertContentDescriptionContains("Display is 3", substring = true)
        display().assertContentDescriptionContains("12 +", substring = true)
    }

    private fun assertAllKeysAreUsable() {
        val keys = SemanticsMatcher("test tag starts with key-") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("key-") == true }
        val nodes = rule.onAllNodes(keys).fetchSemanticsNodes()
        assertTrue("no keys found", nodes.isNotEmpty())
        for (i in nodes.indices) {
            val node = rule.onAllNodes(keys)[i]
            node.assertWidthIsAtLeast(48.dp)
            node.assertHeightIsAtLeast(48.dp)
            node.assert(SemanticsMatcher("has a description") { !it.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty() })
        }
    }

    @Test fun standardKeysAreAtLeast48dpAndDescribed() {
        resetToStandard()
        assertAllKeysAreUsable()
    }

    @Test fun scientificKeysAreAtLeast48dpAndDescribed() {
        pickMode(rule, "scientific")
        assertAllKeysAreUsable()
        resetToStandard()
    }
    @Test fun standard5x4LayoutAndOperatorOrder() {
        resetToStandard()
        val row5 = listOf("Clear", "Backspace", "Percent", "Divide").map { key(it).fetchSemanticsNode().boundsInRoot }
        for (i in 0 until row5.lastIndex) {
            assertTrue("row 5 left-to-right at $i", row5[i].left < row5[i + 1].left)
        }
        val rightCol = listOf("Divide", "Multiply", "Subtract", "Add", "Equals").map { key(it).fetchSemanticsNode().boundsInRoot }
        for (i in 0 until rightCol.lastIndex) {
            assertTrue("right column top-to-bottom at $i", rightCol[i].top < rightCol[i + 1].top)
        }
    }

    @Test fun standardSmartCeCToggle() {
        resetToStandard()
        key("Clear").assertIsDisplayed()
        tap("One", "Two", "Add", "Three", "Four")
        key("ClearEntry").assertIsDisplayed().performClick()
        display().assertContentDescriptionContains("Display is 0", substring = true)
        key("Clear").assertIsDisplayed().performClick()
        display().assertContentDescriptionContains("Display is 0", substring = true)
    }

    @Test fun standardActionBarScrollsAndHas48dpTouchTargets() {
        resetToStandard()
        rule.onNodeWithTag("standard-action-bar").assertIsDisplayed()
        for (tag in listOf("key-Reciprocal", "key-Square", "key-SquareRoot", "mc", "mr", "mplus", "mminus", "ms", "memory-list")) {
            rule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
    }
}

/** The screen in a window of a given size, with no activity: checks the narrow and the wide layouts. */
@RunWith(AndroidJUnit4::class)
class CalculatorLayoutTest {
    @get:Rule(order = 0) val timeout: TestRule = Timeout.seconds(30)
    @get:Rule(order = 1) val rule = createComposeRule()

    private class MemoryStore : ModeStore {
        var mode = SessionMode.Standard
        override fun load() = mode
        override fun save(mode: SessionMode) { this.mode = mode }
    }

    private fun show(width: Int, height: Int, mode: SessionMode = SessionMode.Standard) {
        val vm = CalculatorViewModel(CalculatorSession(mode = mode), MemoryStore())
        rule.setContent { EvenTheme { Box(Modifier.requiredSize(width.dp, height.dp)) { CalculatorScreen(vm, onOpenLicenses = {}) } } }
    }

    @Test fun narrowWindowHasAHistoryButtonAndNoDockedPanel() {
        show(360, 760)
        rule.onNodeWithTag("history-button").assertExists()
        rule.onNodeWithTag("tab-history").assertDoesNotExist()
    }

    @Test fun wideWindowDocksThePanels() {
        show(840, 480)
        rule.onNodeWithTag("history-button").assertDoesNotExist()
        rule.onNodeWithTag("tab-history").assertExists()
        rule.onNodeWithTag("history-panel").assertExists()
    }

    @Test fun wideScientificShowsOg5x7AndDockedPanel() {
        show(840, 480, SessionMode.Scientific)
        rule.onNodeWithTag("flyout-trig").assertExists()
        rule.onNodeWithTag("flyout-function").assertExists()
        rule.onNodeWithTag("key-Mod").assertExists()
        rule.onNodeWithTag("tab-history").assertExists()
        rule.onNodeWithTag("group-0").assertDoesNotExist()
    }

    // ---- programmer ----

    @Test fun programmerHasNoHistoryButKeepsMemory() {
        show(360, 760, SessionMode.Programmer)
        rule.onNodeWithTag("history-button").assertDoesNotExist()
        rule.onNodeWithTag("ms").assertExists()
        rule.onNodeWithTag("memory-list").assertExists()
    }

    @Test fun programmerWideShowsOnlyMemoryDocked() {
        show(840, 480, SessionMode.Programmer)
        rule.onNodeWithTag("tab-history").assertDoesNotExist()
        rule.onNodeWithTag("tab-memory").assertExists()
    }

    @Test fun radixSelectionEnablesHexDigitsAndShowsTheValue() {
        show(360, 760, SessionMode.Programmer)
        rule.onNodeWithTag("key-HexA").assertIsNotEnabled()
        rule.onNodeWithTag("key-Two").performScrollTo().performClick()
        rule.onNodeWithTag("key-Five").performScrollTo().performClick()
        rule.onNodeWithTag("key-Five").performScrollTo().performClick()
        rule.onNodeWithTag("radix-hexadecimal").performScrollTo().performClick()
        rule.onNodeWithTag("radix-hexadecimal").assertIsSelected()
        rule.onNodeWithTag("key-HexA").assertIsEnabled()
        rule.onNodeWithTag("display").assertTextContains("FF", substring = true)
    }

    @Test fun bitToggleChangesTheValue() {
        show(360, 760, SessionMode.Programmer)
        rule.onNodeWithTag("bit-0").performScrollTo().performClick()
        rule.onNodeWithTag("bit-0").assertIsSelected()
        rule.onNodeWithTag("display").assertTextContains("1", substring = true)
    }

    @Test fun byteWordShowsEightToggles() {
        show(360, 760, SessionMode.Programmer)
        rule.onNodeWithTag("bit-63").assertExists()
        rule.onNodeWithTag("word-byte").performClick()
        rule.onNodeWithTag("bit-7").assertExists()
        rule.onNodeWithTag("bit-8").assertDoesNotExist()
        rule.onAllNodes(hasTestTagPrefix("bit-")).assertCountEquals(8)
    }

    @Test fun bitTogglesAnnouncePositionAndValue() {
        show(360, 760, SessionMode.Programmer)
        rule.onNodeWithTag("bit-3").assertContentDescriptionContains("Bit 3", substring = true)
        rule.onNodeWithTag("bit-3").performScrollTo().performClick()
        rule.onNodeWithTag("bit-3").assertContentDescriptionContains("1", substring = true)
    }

    private fun hasTestTagPrefix(prefix: String) =
        SemanticsMatcher("test tag starts with $prefix") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true }
}
