package io.github.svijaykoushik.exact.units

import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import io.github.svijaykoushik.exact.calcunits.ConverterKey
import io.github.svijaykoushik.exact.calcunits.UnitConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConverterViewModelTest {
    private fun vm(region: String = "US", locale: LocaleData = LocaleData.EN_US) =
        ConverterViewModel(UnitConverter(region), LocalizationSettings(locale))

    private fun ConverterViewModel.type(vararg keys: ConverterKey) = keys.forEach(::press)

    @Test fun startsInVolumeWithZero() {
        val v = vm()
        assertEquals("Volume", v.state.value.category.name)
        assertEquals("0", v.state.value.fromText)
        assertEquals(12, v.categories.size)
    }

    @Test fun keysReachTheConverterAndTheStateFlowFollows() {
        val v = vm()
        v.selectCategory(v.categories.first { it.name == "Length" })
        v.type(ConverterKey.Two, ConverterKey.Five)
        assertEquals("25", v.state.value.fromText)
        // US default is centimeters to inches
        assertEquals("9.84252", v.state.value.toText)
    }

    @Test fun selectingUnitsRecalculates() {
        val v = vm()
        v.selectCategory(v.categories.first { it.name == "Length" })
        val units = v.state.value.units
        v.selectFromUnit(units.first { it.name == "Kilometers" })
        v.selectToUnit(units.first { it.name == "Meters" })
        v.type(ConverterKey.One)
        assertEquals("1000", v.state.value.toText)
    }

    @Test fun swapMovesTheResultIntoTheFromField() {
        val v = vm()
        v.selectCategory(v.categories.first { it.name == "Length" })
        val units = v.state.value.units
        v.selectFromUnit(units.first { it.name == "Kilometers" })
        v.selectToUnit(units.first { it.name == "Meters" })
        v.type(ConverterKey.One)
        v.swap()
        assertEquals("1000", v.state.value.fromText)
        assertEquals("Meters", v.state.value.fromUnit.name)
        assertEquals("1", v.state.value.toText)
    }

    @Test fun theRegionDecidesTheDefaultUnits() {
        val us = vm("US").also { it.selectCategory(it.categories.first { c -> c.name == "Length" }) }
        val india = vm("IN").also { it.selectCategory(it.categories.first { c -> c.name == "Length" }) }
        assertEquals("Centimeters", us.state.value.fromUnit.name)
        assertEquals("Inches", india.state.value.fromUnit.name)
    }

    @Test fun negateIsOnlyOfferedWhereTheCategoryAllowsIt() {
        val v = vm()
        assertFalse(v.state.value.category.supportsNegative)
        v.selectCategory(v.categories.first { it.name == "Temperature" })
        assertTrue(v.state.value.category.supportsNegative)
    }

    @Test fun theDigitLimitIsCountedForTheScreen() {
        val v = vm()
        repeat(16) { v.press(ConverterKey.Nine) }
        assertEquals(15, v.state.value.fromText.length)
        assertEquals(1, v.state.value.maxDigitsCount)
    }

    @Test fun theDecimalKeyShowsTheLocalesSeparator() {
        assertEquals(',', vm(locale = LocaleData(decimalSeparator = ',', groupSeparator = '.')).decimalSeparator)
        assertEquals('.', vm().decimalSeparator)
    }

    @Test fun everyConverterKeyHasASessionKeyForItsLabelAndDescription() {
        for (key in ConverterKey.values()) sessionKey(key)
    }
}
