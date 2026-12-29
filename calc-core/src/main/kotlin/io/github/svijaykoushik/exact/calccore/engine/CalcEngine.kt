// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/CalcManager/CEngine/calc.cpp, src/CalcManager/CEngine/sciset.cpp, src/CalcManager/Header Files/CalcEngine.h

package io.github.svijaykoushik.exact.calccore.engine

import io.github.svijaykoushik.exact.calccore.ratpack.AngleType
import io.github.svijaykoushik.exact.calccore.ratpack.NumberFormat
import io.github.svijaykoushik.exact.calccore.ratpack.RatContext

private const val DEFAULT_MAX_DIGITS = 32
private const val DEFAULT_PRECISION = 32
private const val DEFAULT_RADIX = 10
private const val DEFAULT_DEC_SEPARATOR = '.'
private const val DEFAULT_GRP_SEPARATOR = ','
private const val DEFAULT_GRP_STR = "3;0"
private const val DEFAULT_NUMBER_STR = "0"

/** `NUM_WIDTH`, in the order of `IDM_QWORD`, `IDM_DWORD`, ... */
internal enum class NumWidth { QWORD_WIDTH, DWORD_WIDTH, WORD_WIDTH, BYTE_WIDTH }

/** `RadixType`, in the order of `IDM_HEX`, `IDM_DEC`, ... */
internal enum class RadixType { Hex, Decimal, Octal, Binary }

/** Where `RAND` gets its numbers: a double in [0, 1). Upstream seeds a `std::mt19937` from `random_device`. */
internal fun interface RandomSource {
    fun nextDouble(): Double
}

/** The state that upstream keeps in process globals and statics, and shares among the engines of one manager. */
internal class EngineShared(val provider: ResourceProvider = DefaultResourceProvider) {
    val ctx = RatContext()
    val math = RationalMath(ctx)
    val text = EngineText(provider)

    /** `gldPrevious`: what `DisplayNum` last displayed. */
    val lastDisplay = LastDisplay()

    init {
        // InitialOneTimeOnlySetup: the string table is loaded above; now the ratpack constants.
        changeBaseConstants(DEFAULT_RADIX, DEFAULT_MAX_DIGITS, DEFAULT_PRECISION)
    }

    fun changeBaseConstants(radix: Int, maxIntDigits: Int, precision: Int) {
        if (10 == radix) {
            // Base 10 precision for internal computing still needs to be 32, to take care of decimals precisely. For
            // example to get the HI word of a qword, we do a rsh, which depends on getting 18446744073709551615 /
            // 4294967296 = 4294967295.9999917... In other words, precision and # of allowed digits to be entered differ.
            ctx.configure(radix, precision)
        } else {
            ctx.configure(radix, maxIntDigits + 1)
        }
    }
}

/** `LASTDISP`. */
internal class LastDisplay {
    var value: Rational = Rational.of(0)
    var precision: Int = -1
    var radix: Int = 0
    var nFE: Int = -1
    var numWidth: NumWidth? = null
    var intMath: Boolean = false
    var record: Boolean = false
    var useSep: Boolean = false
}

/**
 * `CCalcEngine`: the keystroke state machine shared by the standard, scientific and programmer calculators; only the
 * two flags differ. The members are internal so that the files that port the other `CEngine` sources can extend it.
 */
internal class CalcEngine(
    var fPrecedence: Boolean,
    val fIntegerMode: Boolean,
    val shared: EngineShared,
    val calcDisplay: CalcDisplay?,
    historyDisplay: HistoryDisplay?,
    val randomSource: RandomSource = RandomSource { kotlin.random.Random.nextDouble() },
) {
    val math: RationalMath get() = shared.math
    val text: EngineText get() = shared.text

    var nOpCode = 0 // ID value of operation
    var nPrevOpCode = 0 // opcode which computed the number in currentVal; 0 if it is already bracketed, plain or not yet computed
    var bChangeOp = false
    var bRecord = false // recording or displaying
    var bSetCalcState = false
    val input = CalcInput(DEFAULT_DEC_SEPARATOR)
    var nFE = NumberFormat.Float // scientific notation conversion flag
    var maxTrigonometricNum: Rational = Rational()
    var memoryValue: Rational = Rational()
    var holdVal: Rational = Rational() // the second operand in repetitive calculations (pressing "=" continuously)
    var currentVal: Rational = Rational()
    var lastVal: Rational = Rational() // the left operand
    val parenVals = Array(MAXPRECDEPTH) { Rational() }
    val precedenceVals = Array(MAXPRECDEPTH) { Rational() }
    var bError = false
    var bInv = false
    var bNoPrevEqu = true
    var radix = DEFAULT_RADIX
    var precision = DEFAULT_PRECISION
    var cIntDigitsSav = DEFAULT_MAX_DIGITS
    var decGrouping: List<Int> = emptyList()
    var numberString = DEFAULT_NUMBER_STR
    var nTempCom = 0 // the last command
    var openParenCount = 0
    val nOp = IntArray(MAXPRECDEPTH) // parenthesis operations
    val nPrecOp = IntArray(MAXPRECDEPTH) // precedence operations
    var precedenceOpCount = 0
    var nLastCom = 0
    var angleType = AngleType.Degrees
    var numWidth = NumWidth.QWORD_WIDTH
    var dwWordBitWidth = 0
    var carryBit = 0L // uint64_t
    val historyCollector = HistoryCollector(calcDisplay, historyDisplay, DEFAULT_DEC_SEPARATOR, shared.text)
    private val chopNumbers = Array(4) { Rational() } // word size enforcement
    private val maxDecimalValueStrings = Array(4) { "" } // maximum values of a width, from chopNumbers
    var decimalSeparator: Char = '\u0000' // upstream leaves it uninitialized until SettingsChanged
    var groupSeparator: Char = DEFAULT_GRP_SEPARATOR

    init {
        initChopNumbers()
        dwWordBitWidth = dwWordBitWidthFromNumWidth(numWidth)
        maxTrigonometricNum = math.pow(Rational.of(10), Rational.of(100))
        setRadixTypeAndNumWidth(RadixType.Decimal, numWidth)
        settingsChanged()
        displayNum()
    }

    private fun initChopNumbers() {
        // these rat numbers are set only once and then never change regardless of base or precision changes
        val ctx = shared.ctx
        chopNumbers[0] = Rational(ctx.rat("rat_qword"))
        chopNumbers[1] = Rational(ctx.rat("rat_dword"))
        chopNumbers[2] = Rational(ctx.rat("rat_word"))
        chopNumbers[3] = Rational(ctx.rat("rat_byte"))
        // the max dec number you can support for each of the supported bit lengths: max num in that width / 2 in integer
        with(math) {
            for (i in chopNumbers.indices) {
                var maxVal = chopNumbers[i] / Rational.of(2)
                maxVal = integer(maxVal)
                maxDecimalValueStrings[i] = toString(maxVal, 10, NumberFormat.Float, precision)
            }
        }
    }

    fun getChopNumber(): Rational = chopNumbers[numWidth.ordinal]

    fun getMaxDecimalValueString(): String = maxDecimalValueStrings[numWidth.ordinal]

    /** `PersistedMemObject()` getter. */
    fun persistedMemObject(): Rational = memoryValue

    /** `PersistedMemObject(memObject)` setter. */
    fun persistedMemObject(memObject: Rational) {
        memoryValue = memObject
    }

    fun randomNext(): Double = randomSource.nextDouble()

    fun fInErrorState(): Boolean = bError

    fun isInputEmpty(): Boolean = input.isEmpty() && (numberString.isEmpty() || numberString == "0")

    fun fInRecordingState(): Boolean = bRecord

    fun settingsChanged() {
        val lastDec = decimalSeparator
        val decStr = shared.provider.getCEngineString("sDecimal")
        decimalSeparator = if (decStr.isEmpty()) DEFAULT_DEC_SEPARATOR else decStr[0]
        // Until it can be removed, continue to set ratpak decimal here
        shared.ctx.decimalSeparator = decimalSeparator

        val lastSep = groupSeparator
        val sepStr = shared.provider.getCEngineString("sThousand")
        groupSeparator = if (sepStr.isEmpty()) DEFAULT_GRP_SEPARATOR else sepStr[0]

        val lastDecGrouping = decGrouping
        val grpStr = shared.provider.getCEngineString("sGrouping")
        decGrouping = digitGroupingStringToGroupingVector(if (grpStr.isEmpty()) DEFAULT_GRP_STR else grpStr)

        var numChanged = false
        // if the grouping pattern or thousands symbol changed we need to refresh the display
        if (decGrouping != lastDecGrouping || groupSeparator != lastSep) numChanged = true

        // if the decimal symbol has changed we always do the following things
        if (decimalSeparator != lastDec) {
            // Re-initialize member variables' decimal point.
            input.setDecimalSymbol(decimalSeparator)
            historyCollector.setDecimalSymbol(decimalSeparator)
            // put the new decimal symbol into the table used to draw the decimal key
            text.set(Sids.SIDS_DECIMAL_SEPARATOR, decimalSeparator.toString())
            // we need to redraw to update the decimal point button
            numChanged = true
        }
        if (numChanged) displayNum()
    }

    fun changePrecision(newPrecision: Int) {
        precision = newPrecision
        shared.ctx.configure(radix, newPrecision)
    }

    fun getCurrentRadix(): Int = radix

    fun isCurrentTooBigForTrig(): Boolean = with(math) { ge(currentVal, maxTrigonometricNum) }

    fun getHistoryCollectorCommandsSnapshot(): List<ExpressionCommand> {
        val commands = historyCollector.getCommands().toMutableList()
        if (!historyCollector.fOpndAddedToHistory() && bRecord) {
            commands.add(historyCollector.getOperandCommandsFromString(numberString, currentVal))
        }
        return commands
    }

    // ---- sciset.cpp ----

    /**
     * To be called when either the radix or the num width changes; null in either means "don't change that".
     */
    fun setRadixTypeAndNumWidth(radixType: RadixType?, newNumWidth: NumWidth?) {
        // When in integer mode, the number is represented in 2's complement form. When a bit width is changing, we can
        // change the number representation back to sign, abs num form in ratpak. Soon when display sees this, it will
        // convert to 2's complement form, but this time all high bits will be propagated.
        if (fIntegerMode) {
            val w64Bits = math.toUInt64(currentVal)
            val msb = ((w64Bits ushr (dwWordBitWidth - 1)) and 1L) != 0L // make sure you use the old width
            if (msb) {
                // If high bit is set, then get the decimal number in -ve 2's complement form.
                with(math) {
                    val tempResult = currentVal xor getChopNumber()
                    currentVal = -(tempResult + Rational.of(1))
                }
            }
        }
        if (radixType != null) radix = nRadixFromRadixType(radixType) // radixtype is not even saved
        if (newNumWidth != null) {
            numWidth = newNumWidth
            dwWordBitWidth = dwWordBitWidthFromNumWidth(newNumWidth)
        }
        // inform ratpak that a change in base or precision has occurred
        baseOrPrecisionChanged()
        // display the correct number for the new state (ie convert displayed number to correct base)
        displayNum()
    }

    fun dwWordBitWidthFromNumWidth(width: NumWidth): Int = when (width) {
        NumWidth.DWORD_WIDTH -> 32
        NumWidth.WORD_WIDTH -> 16
        NumWidth.BYTE_WIDTH -> 8
        NumWidth.QWORD_WIDTH -> 64
    }

    private fun nRadixFromRadixType(radixType: RadixType): Int = when (radixType) {
        RadixType.Hex -> 16
        RadixType.Octal -> 8
        RadixType.Binary -> 2
        RadixType.Decimal -> 10
    }

    /** Toggles a given bit into the number representation. Returns the new value, or null if the bit is out of the word. */
    fun tryToggleBit(rat: Rational, wbitno: Int): Rational? {
        val wmax = dwWordBitWidthFromNumWidth(numWidth)
        if (wbitno < 0 || wbitno >= wmax) return null // ignore error, can't happen
        with(math) {
            var result = integer(rat)
            // Remove any variance in how 0 could be represented in rat e.g. -0, 0/n, etc.
            result = if (ne(result, Rational.of(0))) result else Rational.of(0)
            // XOR the result with 2^wbitno power
            return result xor pow(Rational.of(2), Rational.of(wbitno))
        }
    }

    /**
     * Determines the maximum number of digits needed for the current precision, word size and base. This number is
     * conservative towards the small side. Base 10 is a special case and always uses the base 10 precision.
     */
    fun updateMaxIntDigits() {
        if (radix == 10) {
            // if in integer mode you still have to honor the max digits you can enter based on bit width
            cIntDigitsSav = if (fIntegerMode) {
                // the max digits you can enter a decimal in fixed width mode, minus 1: the last digit is checked separately
                getMaxDecimalValueString().length - 1
            } else {
                precision
            }
        } else {
            cIntDigitsSav = dwWordBitWidth / quickLog2(radix)
        }
    }

    private fun baseOrPrecisionChanged() {
        updateMaxIntDigits()
        shared.changeBaseConstants(radix, cIntDigitsSav, precision)
    }

    companion object {
        /** Returns the nearest power of two. */
        fun quickLog2(num: Int): Int {
            var iNum = num
            var iRes = 0
            // while first digit is a zero
            while (iNum and 1 == 0) {
                iRes++
                iNum = iNum shr 1
            }
            // if our number isn't a perfect square
            iNum = iNum shr 1
            if (iNum != 0) {
                // find the largest digit
                iNum = iNum shr 1
                while (iNum != 0) {
                    ++iRes
                    iNum = iNum shr 1
                }
                // and then add two
                iRes += 2
            }
            return iRes
        }
    }
}
