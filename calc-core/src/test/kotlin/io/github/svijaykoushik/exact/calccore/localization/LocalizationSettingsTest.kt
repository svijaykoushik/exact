// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/Calculator.Tests/LocalizationSettingsTests.cs

package io.github.svijaykoushik.exact.calccore.localization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationSettingsTest {
    private val arabic = LocalizationSettings(
        LocaleData(resolvedName = "ar-AE", digits = (0..9).map { '\u0660' + it }, decimalSeparator = '\u066B', groupSeparator = '\u066C'),
    )
    private val enUs = LocalizationSettings()

    @Test fun defaultIsTheMicrosoftFallback() {
        assertEquals("en-US", enUs.getLocaleName())
        assertEquals('.', enUs.getDecimalSeparator())
        assertEquals(',', enUs.getNumberGroupSeparator())
        assertEquals("3;0", enUs.getNumberGroupingStr())
        assertEquals(",", enUs.getListSeparator())
        assertEquals(('0'..'9').toList(), (0..9).map { enUs.getDigitSymbolFromEnUsDigit('0' + it) })
    }

    @Test fun testLocaleName() = assertEquals("en-US", enUs.getLocaleName())

    @Test fun testIsDigitEnUsSetting() {
        assertFalse(arabic.isDigitEnUsSetting())
        assertTrue(enUs.isDigitEnUsSetting())
    }

    @Test fun testLocalizeDisplayValue() = assertEquals("A\u0661\u0662\u0663", arabic.localizeDisplayValue("A123"))

    @Test fun testGetEnglishValueFromLocalizedDigits() =
        assertEquals("A123", arabic.getEnglishValueFromLocalizedDigits("A\u0661\u0662\u0663"))

    @Test fun theDecimalSeparatorBecomesAPoint() {
        val comma = LocalizationSettings(LocaleData(resolvedName = "de-DE", decimalSeparator = ',', groupSeparator = '.', grouping = "3;0"))
        assertEquals("1.5", comma.getEnglishValueFromLocalizedDigits("1,5"))
        assertEquals("1,5", enUs.getEnglishValueFromLocalizedDigits("1,5"))
    }

    @Test fun localizingKeepsOtherCharacters() = assertEquals("\u0661\u066B\u0665e+\u0662", LocalizationSettings(
        LocaleData(resolvedName = "ar-AE", digits = (0..9).map { '\u0660' + it }, decimalSeparator = '\u066B'),
    ).localizeDisplayValue("1\u066B5e+2"))

    @Test fun testIsEnUsDigit() {
        assertFalse(enUs.isEnUsDigit('/'))
        for (c in '0'..'9') assertTrue(enUs.isEnUsDigit(c))
        assertFalse(enUs.isEnUsDigit(':'))
    }

    @Test fun testIsLocalizedDigit() {
        assertTrue(enUs.isLocalizedDigit('0'))
        assertFalse(enUs.isLocalizedDigit('A'))
        assertTrue(arabic.isLocalizedDigit('\u0663'))
        assertFalse(arabic.isLocalizedDigit('3'))
    }

    @Test fun testIsLocalizedHexDigit() {
        assertTrue(enUs.isLocalizedHexDigit('0'))
        assertTrue(enUs.isLocalizedHexDigit('A'))
        assertFalse(enUs.isLocalizedHexDigit('G'))
        assertFalse(enUs.isLocalizedHexDigit('a'))
    }

    @Test fun testRemoveGroupSeparators() = assertEquals("1000000", enUs.removeGroupSeparators("1,000 000"))

    @Test fun aDigitSymbolRequestForANonDigitFails() {
        assertThrows(IllegalArgumentException::class.java) { enUs.getDigitSymbolFromEnUsDigit('a') }
    }

    @Test fun localeDataNeedsTenDigits() {
        assertThrows(IllegalArgumentException::class.java) { LocaleData(digits = listOf('0')) }
    }

    @Test fun everyLocalizedDigitIncludingZeroComesBackAsAscii() {
        for (i in 0..9) assertEquals("$i", ('0' + i).toString(), arabic.getEnglishValueFromLocalizedDigits(('\u0660' + i).toString()))
        for (i in 0..9) assertEquals("$i", ('\u0660' + i).toString(), arabic.localizeDisplayValue(('0' + i).toString()))
    }
}
