// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/UnitConverter.cpp, src/Calculator.ViewModels/UnitConverterViewModel.cs
package io.github.svijaykoushik.exact.calcunits

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A converter category (Length, Temperature, ...). */
class UnitCategory internal constructor(val id: Int, val name: String, val supportsNegative: Boolean) {
    override fun equals(other: Any?): Boolean = other is UnitCategory && other.id == id
    override fun hashCode(): Int = id
    override fun toString(): String = name
}

/** A unit of a category; two units are the same when their ids are. */
class ConverterUnit internal constructor(val id: Int, val name: String, val abbreviation: String) {
    override fun equals(other: Any?): Boolean = other is ConverterUnit && other.id == id
    override fun hashCode(): Int = id
    override fun toString(): String = name
}

/** The keys of the converter keypad: upstream's `Command` without `Reset` and `None`. */
enum class ConverterKey { Zero, One, Two, Three, Four, Five, Six, Seven, Eight, Nine, Decimal, Negate, Backspace, Clear }

/**
 * What the screen shows. [fromText] and [toText] are upstream's ungrouped texts. [maxDigitsCount] counts how often the
 * 15-digit limit dropped a digit (upstream's "max digits reached" callback). [switchedActive] is set after a swap or a
 * change of the from unit: the next digit then starts a new value.
 */
class ConverterState(
    val category: UnitCategory,
    val units: List<ConverterUnit>,
    val fromUnit: ConverterUnit,
    val toUnit: ConverterUnit,
    val fromText: String,
    val toText: String,
    val maxDigitsCount: Int,
    val switchedActive: Boolean,
)

/**
 * The unit converter: a port of upstream's `UnitConverter` model together with the calls the Microsoft view model makes
 * around it. Created like the view model leaves it at start: the first category that has units is selected, with its
 * default units, and the converted text is calculated. Whimsical units, suggested values and currency are not ported.
 *
 * Not thread-safe.
 *
 * @param region two-letter region code that decides the default units (upstream's data loader); `US` by default.
 */
class UnitConverter(val region: String = "US") {
    private class Slot(val unit: ConverterUnit, var isSource: Boolean, var isTarget: Boolean)

    private val flags = RegionFlags(region)
    private val emptyUnit = ConverterUnit(-1, "", "")

    /** Categories in upstream order, without Currency. */
    val categories: List<UnitCategory> = UnitTable.categories.map { UnitCategory(it.id, it.name, it.supportsNegative) }

    private val categoryToUnits = LinkedHashMap<Int, MutableList<Slot>>()
    private val ratioMap = HashMap<Int, Map<Int, ConversionDef>>()

    private var currentCategory: UnitCategory = categories[0]
    private var fromType: ConverterUnit = emptyUnit
    private var toType: ConverterUnit = emptyUnit
    private var currentDisplay = "0"
    private var returnDisplay = ""
    private var currentHasDecimal = false
    private var switchedActive = false
    private var maxDigitsCount = 0

    init {
        resetCategoriesAndRatios()
        // What the view model does once at start: select the current category, then its units.
        val (_, from, to) = setCurrentCategory(currentCategory)
        setCurrentUnitTypes(from, to)
    }

    /** The current state. */
    val state: ConverterState
        get() = ConverterState(
            currentCategory,
            categoryToUnits.getValue(currentCategory.id).map { it.unit },
            fromType,
            toType,
            currentDisplay,
            returnDisplay,
            maxDigitsCount,
            switchedActive,
        )

    /** Selects a category with its default units (or the units last used in it) and recalculates. */
    fun selectCategory(category: UnitCategory) {
        val (_, from, to) = setCurrentCategory(category)
        setCurrentUnitTypes(from, to)
    }

    /** Selects the from unit; selecting another unit than the current one makes the next digit start a new value. */
    fun selectFromUnit(unit: ConverterUnit) = setCurrentUnitTypes(unit, toType)

    /** Selects the to unit. */
    fun selectToUnit(unit: ConverterUnit) = setCurrentUnitTypes(fromType, unit)

    /** Swaps the units and the texts of the two fields, as the view model does; the next digit starts a new value. */
    fun swap() = switchActive(returnDisplay)

    /** Enters a key into the from field and recalculates. */
    fun press(key: ConverterKey) = sendCommand(key)

    // ---- the model

    private fun resetCategoriesAndRatios() {
        switchedActive = false
        currentCategory = categories[0]
        categoryToUnits.clear()
        ratioMap.clear()
        for (category in categories) {
            val defs = UnitTable.units.filter { it.categoryId == category.id && (it.availableIn?.invoke(flags) ?: true) }
            val slots = defs.map { Slot(ConverterUnit(it.id, it.name, it.abbreviation), it.source(flags), it.target(flags)) }
            categoryToUnits[category.id] = slots.toMutableList()
            for (from in slots) {
                val row = HashMap<Int, ConversionDef>()
                val explicit = UnitTable.temperature[from.unit.id]
                if (explicit != null) {
                    for (to in slots) explicit[to.unit.id]?.let { row[to.unit.id] = it }
                } else {
                    val sourceFactor = UnitTable.factors[from.unit.id]
                    if (sourceFactor != null) {
                        for (to in slots) {
                            val targetFactor = UnitTable.factors[to.unit.id]
                            if (targetFactor != null && targetFactor > 0) {
                                row[to.unit.id] = ConversionDef(sourceFactor / targetFactor, 0.0, false)
                            }
                        }
                    }
                }
                ratioMap[from.unit.id] = row
            }
        }
        initializeSelectedUnits()
    }

    private data class Selection(val units: List<ConverterUnit>, val from: ConverterUnit, val to: ConverterUnit)

    private fun setCurrentCategory(input: UnitCategory): Selection {
        if (currentCategory.id != input.id) {
            // Leaving a category remembers its from and to units as that category's defaults.
            for (slot in categoryToUnits.getValue(currentCategory.id)) {
                slot.isSource = slot.unit.id == fromType.id
                slot.isTarget = slot.unit.id == toType.id
            }
            currentCategory = input
            if (!currentCategory.supportsNegative && currentDisplay.startsWith('-')) {
                currentDisplay = currentDisplay.substring(1)
            }
        }
        val units = categoryToUnits.getValue(input.id).map { it.unit }
        initializeSelectedUnits()
        return Selection(units, fromType, toType)
    }

    private fun setCurrentUnitTypes(from: ConverterUnit, to: ConverterUnit) {
        if (fromType != from) switchedActive = true
        fromType = from
        toType = to
        calculate()
    }

    private fun switchActive(newValue: String) {
        val t = fromType
        fromType = toType
        toType = t
        returnDisplay = currentDisplay
        currentDisplay = newValue
        currentHasDecimal = '.' in currentDisplay
        switchedActive = true
    }

    private fun initializeSelectedUnits() {
        val curUnits = categoryToUnits[currentCategory.id] ?: return
        if (curUnits.isNotEmpty()) {
            val isFromUnitValid = fromType != emptyUnit && curUnits.any { it.unit == fromType }
            val isToUnitValid = toType != emptyUnit && curUnits.any { it.unit == toType }
            if (isFromUnitValid && isToUnitValid) return
            var sourceSet = false
            var targetSet = false
            for (cur in curUnits) {
                if (!sourceSet && cur.isSource && !isFromUnitValid) {
                    fromType = cur.unit
                    sourceSet = true
                }
                if (!targetSet && cur.isTarget && !isToUnitValid) {
                    toType = cur.unit
                    targetSet = true
                }
                if (sourceSet && targetSet) return
            }
        }
        fromType = emptyUnit
        toType = emptyUnit
    }

    private fun sendCommand(command: ConverterKey) {
        var clearFront: Boolean
        var clearBack: Boolean
        if (command != ConverterKey.Negate && switchedActive) {
            clearValues()
            switchedActive = false
            clearFront = true
            clearBack = false
        } else {
            clearFront = currentDisplay == "0"
            clearBack = (currentHasDecimal && currentDisplay.length - 1 >= MAXIMUM_DIGITS_ALLOWED) ||
                (!currentHasDecimal && currentDisplay.length >= MAXIMUM_DIGITS_ALLOWED)
        }

        when (command) {
            ConverterKey.Decimal -> {
                clearFront = false
                clearBack = false
                if (!currentHasDecimal) {
                    currentDisplay += '.'
                    currentHasDecimal = true
                }
            }
            ConverterKey.Backspace -> {
                clearFront = false
                clearBack = false
                if ((!currentDisplay.startsWith('-') && currentDisplay.length > 1) || currentDisplay.length > 2) {
                    if (currentDisplay.endsWith('.')) currentHasDecimal = false
                    currentDisplay = currentDisplay.dropLast(1)
                } else {
                    currentDisplay = "0"
                    currentHasDecimal = false
                }
            }
            ConverterKey.Negate -> {
                clearFront = false
                clearBack = false
                if (currentCategory.supportsNegative) {
                    currentDisplay = if (currentDisplay.startsWith('-')) currentDisplay.substring(1) else "-$currentDisplay"
                }
            }
            ConverterKey.Clear -> {
                clearFront = false
                clearBack = false
                clearValues()
            }
            else -> currentDisplay += ('0' + command.ordinal) // Zero..Nine
        }

        if (clearFront) currentDisplay = currentDisplay.substring(1)
        if (clearBack) {
            currentDisplay = currentDisplay.dropLast(1)
            maxDigitsCount++
        }
        calculate()
    }

    private fun clearValues() {
        currentHasDecimal = false
        currentDisplay = "0"
    }

    private fun calculate() {
        if (fromType == emptyUnit || toType == emptyUnit) {
            returnDisplay = UnitNumberFormat.trimTrailingZeros(currentDisplay)
            return
        }
        val conversion = ratioMap.getValue(fromType.id).getValue(toType.id)
        if (conversion.ratio == 1.0 && conversion.offset == 0.0) {
            returnDisplay = UnitNumberFormat.trimTrailingZeros(currentDisplay)
            return
        }
        val currentValue = currentDisplay.toDouble()
        val returnValue = convert(currentValue, conversion)
        val numPreDecimal = UnitNumberFormat.getNumberDigitsWholeNumberPart(returnValue)
        returnDisplay = if (numPreDecimal > MAXIMUM_DIGITS_ALLOWED || (returnValue != 0.0 && abs(returnValue) < MINIMUM_DECIMAL_ALLOWED)) {
            UnitNumberFormat.toScientificNumber(returnValue)
        } else {
            val significant = UnitNumberFormat.getNumberDigits(currentDisplay)
            val precision = if (abs(returnValue) < OPTIMAL_DECIMAL_ALLOWED) {
                MAXIMUM_DIGITS_ALLOWED
            } else {
                // Fewer decimals are needed when the integer part is long.
                val digits = max(OPTIMAL_DIGITS_ALLOWED, min(MAXIMUM_DIGITS_ALLOWED, significant))
                if (digits > numPreDecimal) digits - numPreDecimal else 0
            }
            UnitNumberFormat.trimTrailingZeros(UnitNumberFormat.roundSignificantDigits(returnValue, precision))
        }
    }

    private fun convert(value: Double, c: ConversionDef): Double =
        if (c.offsetFirst) (value + c.offset) * c.ratio else (value * c.ratio) + c.offset

    private companion object {
        const val MAXIMUM_DIGITS_ALLOWED = 15
        const val OPTIMAL_DIGITS_ALLOWED = 7
        const val OPTIMAL_DECIMAL_ALLOWED = 1e-6 // pow(10, -(OPTIMALDIGITSALLOWED - 1))
        const val MINIMUM_DECIMAL_ALLOWED = 1e-14 // pow(10, -(MAXIMUMDIGITSALLOWED - 1))
    }
}
