package io.github.svijaykoushik.exact

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.calccore.session.CalculatorSession
import io.github.svijaykoushik.exact.calccore.session.SessionMode
import io.github.svijaykoushik.exact.calcunits.UnitConverter
import io.github.svijaykoushik.exact.haptics.Haptics
import io.github.svijaykoushik.exact.haptics.LocalHaptics
import io.github.svijaykoushik.exact.haptics.Pulse
import io.github.svijaykoushik.exact.shell.CalculatorScreen
import io.github.svijaykoushik.exact.shell.CalculatorViewModel
import io.github.svijaykoushik.exact.shell.ModeStore
import io.github.svijaykoushik.exact.units.ConverterViewModel
import io.github.svijaykoushik.designsystem.theme.EvenTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/** Which pulse each control asks for (spec: haptic-feedback). What the motor then does is checked by hand. */
@RunWith(AndroidJUnit4::class)
class HapticsFlowTest {
    @get:Rule(order = 0) val timeout: TestRule = Timeout.seconds(30)
    @get:Rule(order = 1) val rule = createComposeRule()

    private val pulses = mutableListOf<Pulse>()

    private class MemoryStore(private var mode: SessionMode, private var converter: Boolean) : ModeStore {
        override fun load() = mode
        override fun save(mode: SessionMode) { this.mode = mode }
        override fun loadConverter() = converter
        override fun saveConverter(open: Boolean) { converter = open }
    }

    private fun show(mode: SessionMode = SessionMode.Standard, converting: Boolean = false, width: Int = 360, height: Int = 760) {
        val vm = CalculatorViewModel(CalculatorSession(mode = mode), MemoryStore(mode, converting))
        val converter = ConverterViewModel(UnitConverter("US"), LocalizationSettings(LocaleData.EN_US))
        rule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(width.dp, height.dp))) {
                CompositionLocalProvider(LocalHaptics provides Haptics { pulses += it }) {
                    EvenTheme { CalculatorScreen(vm, onOpenLicenses = {}, converter = converter) }
                }
            }
        }
    }

    private fun string(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
    private fun node(tag: String) = rule.onNodeWithTag(tag)

    private fun expect(vararg expected: Pulse, action: () -> Unit) {
        pulses.clear()
        action()
        rule.waitForIdle()
        assertEquals(expected.toList(), pulses)
    }

    private fun tap(tag: String, pulse: Pulse) = expect(pulse) { node(tag).performClick() }
    private fun scrollAndTap(tag: String, pulse: Pulse) = expect(pulse) { node(tag).performScrollTo().performClick() }

    @Test fun ordinaryKeysTickAndClearingBuzzes() {
        show()
        tap("key-Seven", Pulse.Tap)
        tap("key-Add", Pulse.Tap)
        tap("key-Equals", Pulse.Tap)
        tap("key-Backspace", Pulse.Tap)
        scrollAndTap("key-Square", Pulse.Tap)
        tap("key-Clear", Pulse.Destructive)
        tap("key-Seven", Pulse.Tap)
        tap("key-ClearEntry", Pulse.Destructive)
        scrollAndTap("ms", Pulse.Tap)
        scrollAndTap("mc", Pulse.Destructive)
    }

    @Test fun memoryBarClearBuzzes() {
        show(mode = SessionMode.Scientific)
        tap("ms", Pulse.Tap)
        tap("mc", Pulse.Destructive)
    }

    @Test fun disabledMemoryKeyIsSilent() {
        show()
        expect { node("mr").performScrollTo().performClick() }
    }

    @Test fun draggingTheActionBarIsSilent() {
        show()
        expect { node("key-Square").performTouchInput { swipeLeft() } }
    }

    @Test fun flyoutButtonAndFlyoutKeyGiveTwoPulses() {
        show(mode = SessionMode.Scientific)
        tap("flyout-trig", Pulse.Tap)
        tap("key-Sin", Pulse.Tap)
    }

    @Test fun programmerControls() {
        show(mode = SessionMode.Programmer)
        scrollAndTap("radix-hexadecimal", Pulse.Tap)
        scrollAndTap("word-dword", Pulse.Tap)
        scrollAndTap("bit-0", Pulse.Tap)
    }

    @Test fun converterKeysAndPickers() {
        show(converting = true)
        tap("converter-key-Seven", Pulse.Tap)
        tap("converter-swap", Pulse.Tap)
        tap("converter-key-Backspace", Pulse.Tap)
        tap("converter-key-Clear", Pulse.Destructive)
        tap("converter-category", Pulse.Tap)
        tap("converter-category-${UnitConverter("US").state.category.id}", Pulse.Tap)
        tap("converter-from-unit", Pulse.Tap)
        tap("converter-from-unit-${UnitConverter("US").state.fromUnit.id}", Pulse.Tap)
    }

    @Test fun navigationIsSilent() {
        show()
        expect { node("menu").performClick() }
        expect { node("mode-scientific").performClick() }
        node("menu").performClick()
        expect { node("drawer-licenses").performClick() }
    }

    @Test fun historySheet() {
        show()
        for (key in listOf("Two", "Add", "Three", "Equals")) node("key-$key").performClick()
        tap("history-button", Pulse.Tap)
        expect(Pulse.Destructive) { rule.onNodeWithContentDescription(string(R.string.history_delete)).performClick() }
    }

    @Test fun memorySheet() {
        show()
        node("key-Five").performClick()
        node("ms").performScrollTo().performClick()
        scrollAndTap("memory-list", Pulse.Tap)
        expect(Pulse.Tap) { rule.onNodeWithContentDescription(string(R.string.memory_item_add)).performClick() }
        expect(Pulse.Destructive) { rule.onNodeWithContentDescription(string(R.string.memory_item_clear)).performClick() }
        node("ms").performScrollTo().performClick()
        expect(Pulse.Destructive) { rule.onNodeWithText(string(R.string.memory_clear_all)).performClick() }
    }

    @Test fun clearingTheHistoryBuzzes() {
        show()
        for (key in listOf("Two", "Add", "Three", "Equals")) node("key-$key").performClick()
        tap("history-button", Pulse.Tap)
        expect(Pulse.Destructive) { rule.onNodeWithText(string(R.string.history_clear)).performClick() }
    }

    @Test fun sidePanelTabs() {
        show(width = 900, height = 700)
        tap("tab-memory", Pulse.Tap)
        tap("tab-history", Pulse.Tap)
    }

    @Test fun displayIsSilentOnTapAndCopyGivesTwoPulses() {
        show()
        expect { node("display").performClick() }
        node("display").performTouchInput { longClick() }
        expect(Pulse.Tap) { rule.onNodeWithText(string(R.string.display_copy)).performClick() }
    }

    @Test fun licensesBackIsSilent() {
        rule.setContent {
            CompositionLocalProvider(LocalHaptics provides Haptics { pulses += it }) {
                EvenTheme { LicensesScreen(noticeText = "notice", onBack = {}) }
            }
        }
        expect { rule.onNodeWithText("Back").performClick() }
    }
}
