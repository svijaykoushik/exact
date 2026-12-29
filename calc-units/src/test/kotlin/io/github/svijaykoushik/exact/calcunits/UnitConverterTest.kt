package io.github.svijaykoushik.exact.calcunits

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The scenarios of the unit-conversion requirements. Unit ids are upstream's. */
class UnitConverterTest {
    private val volume = 4
    private val length = 5
    private val temperature = 7
    private val data = 13
    private val power = 12

    private val km = 33
    private val m = 34
    private val cm = 30
    private val inch = 32
    private val celsius = 46
    private val fahrenheit = 47
    private val yottabyte = 160
    private val megabyte = 18

    private fun UnitConverter.category(id: Int) = selectCategory(categories.first { it.id == id })
    private fun UnitConverter.from(id: Int) = selectFromUnit(state.units.first { it.id == id })
    private fun UnitConverter.to(id: Int) = selectToUnit(state.units.first { it.id == id })
    private fun UnitConverter.type(text: String) {
        for (c in text) {
            press(
                when (c) {
                    '.' -> ConverterKey.Decimal
                    '-' -> ConverterKey.Negate
                    else -> ConverterKey.values()[c - '0']
                },
            )
        }
    }

    private fun converter(category: Int, from: Int, to: Int, region: String = "US") =
        UnitConverter(region).also {
            it.category(category)
            it.from(from)
            it.to(to)
        }

    // ---- Categories and units

    @Test
    fun categoryListWithoutCurrencyInUpstreamOrder() {
        val names = UnitConverter().categories.map { it.name }
        assertEquals(12, names.size)
        assertEquals("Volume", names.first())
        assertFalse("Currency" in names)
    }

    @Test
    fun lengthUnitsAreTheNonWhimsicalOnesInUpstreamOrder() {
        val c = UnitConverter()
        c.category(length)
        assertEquals(
            listOf("Angstroms", "Nanometers", "Microns", "Millimeters", "Centimeters", "Meters", "Kilometers", "Inches", "Feet", "Yards", "Miles", "Nautical miles"),
            c.state.units.map { it.name },
        )
    }

    @Test
    fun theFirstCategoryAtStartIsVolumeWithZeroEntered() {
        val s = UnitConverter().state
        assertEquals(volume, s.category.id)
        assertEquals("0", s.fromText)
        assertEquals("0", s.toText)
    }

    // ---- Default units

    @Test
    fun defaultLengthInTheUs() {
        val c = UnitConverter("US")
        c.category(length)
        assertEquals(cm, c.state.fromUnit.id)
        assertEquals(inch, c.state.toUnit.id)
    }

    @Test
    fun defaultLengthInASiRegion() {
        val c = UnitConverter("IN")
        c.category(length)
        assertEquals(inch, c.state.fromUnit.id)
        assertEquals(cm, c.state.toUnit.id)
    }

    @Test
    fun pyeongOnlyInTheRegionsThatHaveIt() {
        fun areaNames(region: String) = UnitConverter(region).also { it.category(9) }.state.units.map { it.name }
        assertTrue(areaNames("JP").any { it.startsWith("Pyeong") })
        assertFalse(areaNames("US").any { it.startsWith("Pyeong") })
    }

    @Test
    fun pyeongRegionsAreJapanTaiwanAndTheTwoKoreas() {
        for (region in listOf("JP", "TW", "KP", "KR")) assertTrue(region, RegionFlags(region).usePyeong)
        for (region in listOf("US", "GB", "IN", "CN", "")) assertFalse(region, RegionFlags(region).usePyeong)
    }

    @Test
    fun regionFlagsFollowTheUpstreamLoader() {
        for (region in listOf("US", "FM", "MH", "PW")) {
            assertTrue(region, RegionFlags(region).useUSCustomaryAndFahrenheit)
            assertTrue(region, RegionFlags(region).useFahrenheit)
        }
        val liberia = RegionFlags("LR")
        assertTrue(liberia.useUSCustomary && liberia.useFahrenheit && !liberia.useUSCustomaryAndFahrenheit)
        for (region in listOf("BS", "KY")) {
            assertTrue(region, RegionFlags(region).useFahrenheit)
            assertFalse(region, RegionFlags(region).useUSCustomary)
        }
        assertTrue(RegionFlags("IN").useSI)
        assertFalse(RegionFlags("IN").useFahrenheit)
        assertTrue(RegionFlags("GB").useWattInsteadOfKilowatt)
        assertFalse(RegionFlags("US").useWattInsteadOfKilowatt)
    }

    @Test
    fun wattReplacesKilowattAsTheDefaultInGreatBritain() {
        val gb = UnitConverter("GB").also { it.category(power) }
        val us = UnitConverter("US").also { it.category(power) }
        assertEquals(45, gb.state.fromUnit.id)
        assertEquals(44, us.state.fromUnit.id)
    }

    @Test
    fun aCategoryRemembersTheUnitsLastUsedInIt() {
        val c = UnitConverter()
        c.category(length)
        c.from(km)
        c.to(m)
        c.category(temperature)
        c.category(length)
        assertEquals(km, c.state.fromUnit.id)
        assertEquals(m, c.state.toUnit.id)
    }

    // ---- Conversion

    @Test
    fun linear() {
        val c = converter(length, km, m)
        c.type("1")
        assertEquals("1000", c.state.toText)
    }

    @Test
    fun temperature() {
        val c = converter(temperature, celsius, fahrenheit)
        c.type("100")
        assertEquals("212", c.state.toText)
    }

    @Test
    fun temperatureWithTheOffsetFirst() {
        val c = converter(temperature, fahrenheit, celsius)
        c.type("212")
        assertEquals("100", c.state.toText)
    }

    @Test
    fun sameUnitCopiesTheTextWithTrailingZerosTrimmed() {
        val c = converter(length, m, m)
        c.type("1.50")
        assertEquals("1.50", c.state.fromText)
        assertEquals("1.5", c.state.toText)
    }

    // ---- Result text

    @Test
    fun largeResultsAreScientific() {
        val c = converter(data, yottabyte, megabyte)
        c.type("1")
        assertEquals("1.000000e+18", c.state.toText)
    }

    @Test
    fun resultsAreTrimmed() {
        val c = converter(length, inch, cm)
        c.type("1")
        assertEquals("2.54", c.state.toText)
    }

    // ---- Entry

    @Test
    fun decimalEntry() {
        val c = converter(length, km, m)
        c.type("1.5")
        assertEquals("1.5", c.state.fromText)
        assertEquals("1500", c.state.toText)
    }

    @Test
    fun aSecondDecimalSeparatorIsIgnored() {
        val c = converter(length, km, m)
        c.type("1.5.")
        assertEquals("1.5", c.state.fromText)
    }

    @Test
    fun backspaceToZero() {
        val c = converter(length, km, m)
        c.type("7")
        c.press(ConverterKey.Backspace)
        assertEquals("0", c.state.fromText)
        c.type("12")
        c.press(ConverterKey.Backspace)
        assertEquals("1", c.state.fromText)
    }

    @Test
    fun backspaceOverTheDecimalSeparatorAllowsANewOne() {
        val c = converter(length, km, m)
        c.type("1.")
        c.press(ConverterKey.Backspace)
        c.type(".5")
        assertEquals("1.5", c.state.fromText)
    }

    @Test
    fun clearSetsZero() {
        val c = converter(length, km, m)
        c.type("12.5")
        c.press(ConverterKey.Clear)
        assertEquals("0", c.state.fromText)
        assertEquals("0", c.state.toText)
    }

    @Test
    fun leadingZeroIsReplaced() {
        val c = converter(length, km, m)
        c.type("0001")
        assertEquals("1", c.state.fromText)
    }

    @Test
    fun theFifteenDigitLimitDropsTheNextDigitAndCountsIt() {
        val c = converter(length, km, m)
        c.type("1234567890123456")
        assertEquals("123456789012345", c.state.fromText)
        assertEquals(1, c.state.maxDigitsCount)
        c.type("7")
        assertEquals(2, c.state.maxDigitsCount)
    }

    @Test
    fun theLimitCountsTheDigitsAndNotTheDecimalSeparator() {
        val c = converter(length, km, m)
        c.type("1.23456789012345")
        assertEquals("1.23456789012345", c.state.fromText)
        assertEquals(0, c.state.maxDigitsCount)
        c.type("6")
        assertEquals(1, c.state.maxDigitsCount)
    }

    @Test
    fun negateOnlyWhereTheCategorySupportsIt() {
        val t = converter(temperature, celsius, fahrenheit)
        t.type("5")
        t.press(ConverterKey.Negate)
        assertEquals("-5", t.state.fromText)
        t.press(ConverterKey.Negate)
        assertEquals("5", t.state.fromText)
        val l = converter(length, km, m)
        l.type("5")
        l.press(ConverterKey.Negate)
        assertEquals("5", l.state.fromText)
    }

    @Test
    fun leavingForACategoryWithoutNegativesDropsTheMinus() {
        val c = converter(temperature, celsius, fahrenheit)
        c.type("5")
        c.press(ConverterKey.Negate)
        c.category(length)
        assertEquals("5", c.state.fromText)
    }

    @Test
    fun negateBeforeAnyDigitKeepsTheZero() {
        // Upstream only drops a leading "0", not "-0": the text becomes -0273.
        val c = converter(temperature, celsius, fahrenheit)
        c.press(ConverterKey.Negate)
        c.type("273")
        assertEquals("-0273", c.state.fromText)
    }

    // ---- Swap and unit change

    @Test
    fun swapMovesTheConvertedTextIntoTheFromField() {
        val c = converter(length, km, m)
        c.type("1")
        c.swap()
        assertEquals(m, c.state.fromUnit.id)
        assertEquals(km, c.state.toUnit.id)
        assertEquals("1000", c.state.fromText)
        assertEquals("1", c.state.toText)
        assertTrue(c.state.switchedActive)
    }

    @Test
    fun aDigitAfterASwapStartsANewValue() {
        val c = converter(length, km, m)
        c.type("1")
        c.swap()
        c.type("5")
        assertEquals("5", c.state.fromText)
        assertEquals("0.005", c.state.toText)
        assertFalse(c.state.switchedActive)
    }

    @Test
    fun changingTheToUnitRecalculates() {
        val c = converter(length, km, m)
        c.type("1")
        c.to(cm)
        assertEquals("100000", c.state.toText)
        c.type("2")
        assertEquals("12", c.state.fromText)
    }

    @Test
    fun changingTheFromUnitMakesTheNextDigitStartANewValue() {
        val c = converter(length, km, m)
        c.type("12")
        c.from(inch)
        assertTrue(c.state.switchedActive)
        c.type("3")
        assertEquals("3", c.state.fromText)
    }
}
