package io.github.svijaykoushik.exact

import android.content.Context
import android.media.SoundPool
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.calccore.session.CalculatorSession
import io.github.svijaykoushik.exact.calccore.session.SessionMode
import io.github.svijaykoushik.exact.calcunits.UnitConverter
import io.github.svijaykoushik.exact.shell.CalculatorScreen
import io.github.svijaykoushik.exact.shell.CalculatorViewModel
import io.github.svijaykoushik.exact.shell.ModeStore
import io.github.svijaykoushik.exact.shell.PreferencesModeStore
import io.github.svijaykoushik.exact.sounds.KeySounds
import io.github.svijaykoushik.exact.sounds.LocalSounds
import io.github.svijaykoushik.exact.sounds.Sound
import io.github.svijaykoushik.exact.sounds.Sounds
import io.github.svijaykoushik.exact.sounds.samples
import io.github.svijaykoushik.exact.sounds.wav
import io.github.svijaykoushik.exact.units.ConverterViewModel
import io.github.svijaykoushik.designsystem.theme.EvenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.rules.Timeout
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** Which sound each control asks for, and the drawer setting (spec: key-sounds). What is heard is checked by hand. */
@RunWith(AndroidJUnit4::class)
class KeySoundsFlowTest {
    @get:Rule(order = 0) val timeout: TestRule = Timeout.seconds(30)
    @get:Rule(order = 1) val rule = createComposeRule()

    private val played = mutableListOf<Sound>()

    private class MemoryStore(private var mode: SessionMode, private var converter: Boolean) : ModeStore {
        override fun load() = mode
        override fun save(mode: SessionMode) { this.mode = mode }
        override fun loadConverter() = converter
        override fun saveConverter(open: Boolean) { converter = open }
    }

    private fun show(mode: SessionMode = SessionMode.Standard, converting: Boolean = false) {
        val vm = CalculatorViewModel(CalculatorSession(mode = mode), MemoryStore(mode, converting))
        val converter = ConverterViewModel(UnitConverter("US"), LocalizationSettings(LocaleData.EN_US))
        rule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(360.dp, 760.dp))) {
                CompositionLocalProvider(LocalSounds provides Sounds { played += it }) {
                    EvenTheme { CalculatorScreen(vm, onOpenLicenses = {}, converter = converter) }
                }
            }
        }
    }

    private fun node(tag: String) = rule.onNodeWithTag(tag)

    private fun expect(vararg expected: Sound, action: () -> Unit) {
        played.clear()
        action()
        rule.waitForIdle()
        assertEquals(expected.toList(), played)
    }

    private fun tap(tag: String, sound: Sound) = expect(sound) { node(tag).performClick() }

    @Test fun digitsOperatorsEqualsAndClearing() {
        show()
        tap("key-Two", Sound.Digit2)
        tap("key-Multiply", Sound.Multiply)
        tap("key-Three", Sound.Digit3)
        tap("key-Equals", Sound.Equals)
        tap("key-Backspace", Sound.Click)
        tap("key-Decimal", Sound.Click)
        expect(Sound.Click) { node("key-SquareRoot").performScrollTo().performClick() }
        tap("key-Clear", Sound.Fall)
        tap("key-Zero", Sound.Digit0)
        tap("key-Seven", Sound.Digit7)
        tap("key-ClearEntry", Sound.Fall)
        expect(Sound.Click) { node("ms").performScrollTo().performClick() }
        expect(Sound.Fall) { node("mc").performScrollTo().performClick() }
    }

    @Test fun disabledKeyIsSilent() {
        show()
        expect { node("mr").performScrollTo().performClick() }
    }

    @Test fun hexLettersClickAndDigitsKeepTheirNotes() {
        show(mode = SessionMode.Programmer)
        node("radix-hexadecimal").performScrollTo().performClick()
        expect(Sound.Click) { node("key-HexA").performScrollTo().performClick() }
        expect(Sound.Digit9) { node("key-Nine").performScrollTo().performClick() }
    }

    @Test fun converterKeys() {
        show(converting = true)
        tap("converter-key-Five", Sound.Digit5)
        tap("converter-swap", Sound.Click)
        tap("converter-key-Backspace", Sound.Click)
        tap("converter-key-Clear", Sound.Fall)
    }

    @Test fun drawerShowsTheChoicesStaysOpenAndIsSilent() {
        show()
        expect { openDrawer(rule) }
        node("sounds-off").performScrollTo().assertIsSelected()
        expect { node("sounds-music").performScrollTo().performClick() }
        node("sounds-music").assertIsDisplayed().assertIsSelected()
        node("sounds-off").assertIsNotSelected()
        node("sounds-beep").performScrollTo().assertIsNotSelected()
    }

    @Test fun theDeviceLoadsAndPlaysEverySound() {
        val directory = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val statuses = LinkedBlockingQueue<Int>()
        val pool = SoundPool.Builder().build()
        try {
            pool.setOnLoadCompleteListener { _, _, status -> statuses.put(status) }
            for (sound in Sound.entries) {
                val file = File(directory, "test-${sound.name}.wav").apply { writeBytes(wav(samples(sound))) }
                val id = pool.load(file.path, 1)
                assertEquals(sound.name, 0, statuses.poll(5, TimeUnit.SECONDS))
                assertNotEquals(sound.name, 0, pool.play(id, 0f, 0f, 1, 0, 1f))
                file.delete()
            }
        } finally {
            pool.release()
        }
    }

    @Test fun theChoiceIsKeptInThePreferences() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("calculator", Context.MODE_PRIVATE)
        val before = prefs.getString("keySounds", null)
        try {
            PreferencesModeStore(context).saveKeySounds(KeySounds.Beep)
            assertEquals(KeySounds.Beep, PreferencesModeStore(context).loadKeySounds())
            prefs.edit().putString("keySounds", "Trumpet").commit()
            assertEquals(KeySounds.Off, PreferencesModeStore(context).loadKeySounds())
        } finally {
            prefs.edit().putString("keySounds", before).commit()
        }
    }
}
