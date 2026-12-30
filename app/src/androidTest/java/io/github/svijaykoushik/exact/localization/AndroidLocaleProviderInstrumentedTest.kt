package io.github.svijaykoushik.exact.localization

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.calccore.session.CalculatorSession
import io.github.svijaykoushik.exact.calccore.session.Key
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class AndroidLocaleProviderInstrumentedTest {
    @Test fun enUsFormatting() {
        val data = AndroidLocaleProvider.localeData(Locale.forLanguageTag("en-US"))
        assertEquals('.', data.decimalSeparator)
        assertEquals(',', data.groupSeparator)
        assertEquals("3;0", data.grouping)
        assertEquals("100,000", LocalizationSettings(data).localizeDisplayValue("100,000"))
    }

    @Test fun enInFormattingUsesSecondaryGrouping() {
        val data = AndroidLocaleProvider.localeData(Locale.forLanguageTag("en-IN"))
        assertEquals('.', data.decimalSeparator)
        assertEquals(',', data.groupSeparator)
        assertEquals("3;2;0", data.grouping)
    }

    @Test fun deDeFormatting() {
        val data = AndroidLocaleProvider.localeData(Locale.forLanguageTag("de-DE"))
        assertEquals(',', data.decimalSeparator)
        assertEquals('.', data.groupSeparator)
        assertEquals("3;0", data.grouping)
    }

    @Test fun enInSessionFormats100000AsIndianGrouping() {
        val settings = LocalizationSettings(AndroidLocaleProvider.localeData(Locale.forLanguageTag("en-IN")))
        val session = CalculatorSession(settings)
        session.press(Key.One)
        repeat(5) { session.press(Key.Zero) }
        assertEquals("1,00,000", session.state.primaryText)
    }
}
