package io.github.svijaykoushik.exact.units

import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class ConverterTextTest {
    private val us = LocalizationSettings(LocaleData.EN_US)

    @Test fun groupsTheIntegerPartInThrees() {
        assertEquals("1,000", localizedConverterText("1000", us))
        assertEquals("999", localizedConverterText("999", us))
        assertEquals("123,456,789,012,345", localizedConverterText("123456789012345", us))
        assertEquals("-1,234,567.891", localizedConverterText("-1234567.891", us))
    }

    @Test fun leavesTheFractionUngrouped() {
        assertEquals("0.123456789", localizedConverterText("0.123456789", us))
        assertEquals("1,000.000001", localizedConverterText("1000.000001", us))
    }

    @Test fun keepsATrailingDecimalSeparatorAndALeadingZero() {
        assertEquals("5.", localizedConverterText("5.", us))
        assertEquals("0.", localizedConverterText("0.", us))
        assertEquals("-0,273", localizedConverterText("-0273", us))
        assertEquals("-027", localizedConverterText("-027", us))
    }

    @Test fun scientificTextKeepsItsExponent() {
        assertEquals("1.000000e+18", localizedConverterText("1.000000e+18", us))
        assertEquals("-2.500000e-15", localizedConverterText("-2.500000e-15", us))
    }

    @Test fun usesTheLocalesSeparators() {
        val german = LocalizationSettings(LocaleData(decimalSeparator = ',', groupSeparator = '.'))
        assertEquals("1.234.567,5", localizedConverterText("1234567.5", german))
    }

    @Test fun usesTheLocalesDigits() {
        val arabic = LocalizationSettings(LocaleData(digits = ('\u0660'..'\u0669').toList()))
        assertEquals("\u0661,\u0662\u0663\u0664", localizedConverterText("1234", arabic))
    }

    @Test fun otherTextOnlyGetsTheLocalesDigits() {
        assertEquals("abc", localizedConverterText("abc", us))
        assertEquals("", localizedConverterText("", us))
    }

    @Test fun groupingStringsFollowTheWindowsMeaning() {
        assertEquals("1,234,567", groupDigits("1234567", "3;0", ","))
        assertEquals("12,34,567", groupDigits("1234567", "3;2;0", ","))
        assertEquals("1,23,45,67,890", groupDigits("1234567890", "3;2;0", ","))
        assertEquals("1234,567", groupDigits("1234567", "3", ","))
        assertEquals("1234567", groupDigits("1234567", "0;0", ","))
        assertEquals("1234567", groupDigits("1234567", "0", ","))
        assertEquals("1234567", groupDigits("1234567", "", ","))
        assertEquals("123", groupDigits("123", "3;0", ","))
        assertEquals("1 234", groupDigits("1234", "3;0", " "))
    }

    @Test fun theRegionComesFromTheLocaleAndDefaultsToTheUs() {
        assertEquals("US", regionOf(Locale.US))
        assertEquals("GB", regionOf(Locale("en", "GB")))
        assertEquals("DE", regionOf(Locale("de", "de")))
        assertEquals("US", regionOf(Locale.ENGLISH))
    }
}
