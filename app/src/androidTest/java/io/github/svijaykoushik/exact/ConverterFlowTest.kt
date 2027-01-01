package io.github.svijaykoushik.exact

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.calccore.session.CalculatorSession
import io.github.svijaykoushik.exact.calccore.session.SessionMode
import io.github.svijaykoushik.exact.calcunits.UnitConverter
import io.github.svijaykoushik.exact.shell.CalculatorScreen
import io.github.svijaykoushik.exact.shell.CalculatorViewModel
import io.github.svijaykoushik.exact.shell.ModeStore
import io.github.svijaykoushik.exact.units.ConverterViewModel
import io.github.svijaykoushik.designsystem.theme.EvenTheme
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/** The converter screen in windows of a given size, with no activity (spec: unit-converter-screen). */
@RunWith(AndroidJUnit4::class)
class ConverterLayoutTest {
    @get:Rule(order = 0) val timeout: TestRule = Timeout.seconds(30)
    @get:Rule(order = 1) val rule = createComposeRule()

    private class MemoryStore(var converter: Boolean = true) : ModeStore {
        var mode = SessionMode.Standard
        override fun load() = mode
        override fun save(mode: SessionMode) { this.mode = mode }
        override fun loadConverter() = converter
        override fun saveConverter(open: Boolean) { converter = open }
    }

    private fun show(width: Int = 360, height: Int = 760, region: String = "US", store: ModeStore = MemoryStore()) {
        val vm = CalculatorViewModel(CalculatorSession(mode = store.load()), store)
        val converter = ConverterViewModel(UnitConverter(region), LocalizationSettings(LocaleData.EN_US))
        rule.setContent { EvenTheme { Box(Modifier.requiredSize(width.dp, height.dp)) { CalculatorScreen(vm, onOpenLicenses = {}, converter = converter) } } }
    }

    private fun tap(vararg keys: String) = keys.forEach { rule.onNodeWithTag("converter-key-$it").performClick() }

    private fun pick(category: Int, from: Int? = null, to: Int? = null) {
        rule.onNodeWithTag("converter-category").performClick()
        rule.onNodeWithTag("converter-category-$category").performClick()
        if (from != null) {
            rule.onNodeWithTag("converter-from-unit").performClick()
            rule.onNodeWithTag("converter-from-unit-$from").performClick()
        }
        if (to != null) {
            rule.onNodeWithTag("converter-to-unit").performClick()
            rule.onNodeWithTag("converter-to-unit-$to").performClick()
        }
    }

    @Test fun opensWithTheDefaultsAndNoHistoryOrMemoryControls() {
        show()
        rule.onNodeWithTag("converter-from").assertContentDescriptionContains("0", substring = true)
        rule.onNodeWithTag("converter-category").assertContentDescriptionContains("Volume", substring = true)
        for (tag in listOf("history-button", "mc", "mr", "mplus", "mminus", "ms", "memory-list", "display")) {
            rule.onNodeWithTag(tag).assertDoesNotExist()
        }
    }

    @Test fun wideWindowDocksNoPanels() {
        show(width = 840, height = 480)
        rule.onNodeWithTag("tab-history").assertDoesNotExist()
        rule.onNodeWithTag("tab-memory").assertDoesNotExist()
        rule.onNodeWithTag("converter-from").assertExists()
    }

    @Test fun typingShowsTheConversion() {
        show()
        pick(category = 5)
        tap("Two", "Five")
        rule.onNodeWithTag("converter-from").assertContentDescriptionContains("25", substring = true)
        // US defaults: centimeters to inches
        rule.onNodeWithTag("converter-to").assertContentDescriptionContains("9.84252", substring = true)
    }

    @Test fun categoryAndUnitSelectionConvertTemperature() {
        show()
        pick(category = 7, from = 46, to = 47)
        tap("One", "Zero", "Zero")
        rule.onNodeWithTag("converter-to").assertContentDescriptionContains("212", substring = true)
    }

    @Test fun groupsTheValueLikeTheCalculator() {
        show()
        pick(category = 5, from = 33, to = 34)
        tap("One")
        rule.onNodeWithTag("converter-to").assertContentDescriptionContains("1,000", substring = true)
    }

    @Test fun swapMovesTheResultIntoTheFromField() {
        show()
        pick(category = 5, from = 33, to = 34)
        tap("One")
        rule.onNodeWithTag("converter-swap").performClick()
        rule.onNodeWithTag("converter-from").assertContentDescriptionContains("1,000", substring = true)
        rule.onNodeWithTag("converter-from").assertContentDescriptionContains("Meters", substring = true)
        rule.onNodeWithTag("converter-to").assertContentDescriptionContains("Kilometers", substring = true)
    }

    @Test fun negateIsOnlyEnabledWhereTheCategoryAllowsIt() {
        show()
        rule.onNodeWithTag("converter-key-Negate").assertIsNotEnabled()
        pick(category = 7)
        rule.onNodeWithTag("converter-key-Negate").assertIsEnabled()
    }

    @Test fun fieldsAnnounceValueAndUnit() {
        show()
        pick(category = 5)
        tap("Two", "Five")
        rule.onNodeWithTag("converter-from").assertContentDescriptionContains("Centimeters", substring = true)
        rule.onNodeWithTag("converter-to").assertContentDescriptionContains("Inches", substring = true)
    }

    @Test fun keysAreAtLeast48dp() {
        show()
        for (key in listOf("Zero", "Five", "Nine", "Decimal", "Negate", "Backspace", "Clear")) {
            rule.onNodeWithTag("converter-key-$key").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
        rule.onNodeWithTag("converter-swap").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test fun drawerOffersFourModesAndMarksTheConverter() {
        show()
        openDrawer(rule)
        for (mode in listOf("standard", "scientific", "programmer", "converter")) rule.onNodeWithTag("mode-$mode").assertExists()
        rule.onNodeWithTag("mode-converter").assertIsSelected()
    }

    @Test fun dropdownPillsShowInvertedTriangleIndicator() {
        show()
        for (tag in listOf("converter-category", "converter-from-unit", "converter-to-unit")) {
            rule.onNodeWithTag(tag).assertTextContains("▾", substring = true)
        }
    }

    @Test fun aRememberedConverterOpensAgain() {
        val store = MemoryStore(converter = true)
        show(store = store)
        rule.onNodeWithTag("converter-from").assertExists()
    }

    @Test fun pickingACalculatorModeLeavesTheConverter() {
        show()
        pickMode(rule, "scientific")
        rule.onNodeWithTag("converter-from").assertDoesNotExist()
        rule.onNodeWithTag("display").assertExists()
        pickMode(rule, "converter")
        rule.onNodeWithTag("converter-from").assertExists()
    }
}

/** The converter in the activity: its state survives a rotation (spec: unit-converter-screen). */
@RunWith(AndroidJUnit4::class)
class ConverterRotationTest {
    @get:Rule(order = 0) val timeout: TestRule = Timeout.seconds(30)
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun selectionAndValuesSurviveRotation() {
        pickMode(rule, "converter")
        rule.onNodeWithTag("converter-category").performClick()
        rule.onNodeWithTag("converter-category-7").performClick()
        rule.onNodeWithTag("converter-from-unit").performClick()
        rule.onNodeWithTag("converter-from-unit-46").performClick()
        rule.onNodeWithTag("converter-to-unit").performClick()
        rule.onNodeWithTag("converter-to-unit-47").performClick()
        for (key in listOf("One", "Zero", "Zero")) rule.onNodeWithTag("converter-key-$key").performClick()
        rule.activityRule.scenario.recreate()
        rule.onNodeWithTag("converter-from").assertContentDescriptionContains("100", substring = true)
        rule.onNodeWithTag("converter-from").assertContentDescriptionContains("Celsius", substring = true)
        rule.onNodeWithTag("converter-to").assertContentDescriptionContains("212", substring = true)
        // leave the app in the calculator, as the other flow tests expect
        pickMode(rule, "standard")
    }
}
