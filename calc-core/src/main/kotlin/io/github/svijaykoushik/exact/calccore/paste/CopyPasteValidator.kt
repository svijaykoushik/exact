// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/Calculator.ViewModels/Common/CopyPasteManager.cs, src/Calculator.ViewModels/Common/NumberBase.cs, src/Calculator.ViewModels/Common/BitLength.cs, src/Calculator.ViewModels/Common/NavCategory.cs

package io.github.svijaykoushik.exact.calccore.paste

import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings
import java.util.regex.Pattern
import kotlin.math.ceil
import kotlin.math.ln

/** `ViewMode`: the calculator and converter modes. */
enum class ViewMode {
    None, Standard, Scientific, Programmer, Date, Volume, Length, Weight, Temperature, Energy, Area, Speed, Time, Power, Data, Pressure, Angle,
    Currency, Graphing,
}

/** `CategoryGroupType`. */
enum class CategoryGroupType { None, Calculator, Converter }

/** `NumberBase`; [code] is upstream's value, the programmer pattern table is indexed by `code − Hex.code`. */
enum class NumberBase(val code: Int) { Unknown(-1), Hex(5), Dec(6), Oct(7), Bin(8) }

/** `BitLength`; [bits] is upstream's value. */
enum class BitLength(val bits: Int) { Unknown(-1), Byte(8), Word(16), DWord(32), QWord(64) }

/** `CopyPasteMaxOperandLengthAndValue`. */
data class MaxOperandLengthAndValue(val maxLength: Long, val maxValue: ULong)

/**
 * The pure part of `CopyPasteManager`: which pasted text each mode accepts, and how it is cut into operands. The
 * clipboard calls are not here, and the settings upstream reads from a process-wide instance are a parameter.
 */
object CopyPasteValidator {
    const val PASTE_ERROR_STRING = "NoOp"
    const val MAX_STANDARD_OPERAND_LENGTH = 16
    const val MAX_SCIENTIFIC_OPERAND_LENGTH = 32
    const val MAX_CONVERTER_INPUT_LENGTH = 16
    const val MAX_OPERAND_COUNT = 100
    const val MAX_EXPONENT_LENGTH = 4
    const val MAX_PROGRAMMER_BIT_LENGTH = 64
    const val MAX_PASTEABLE_LENGTH = 512

    private const val VALID_BASIC = "0123456789+-.e"
    private const val VALID_STANDARD = "$VALID_BASIC*/"
    private const val VALID_SCIENTIFIC = "$VALID_STANDARD()^%"
    private const val VALID_PROGRAMMER = "$VALID_STANDARD()%abcdfABCDEF"

    private const val WSPC = "[\\s\\x85]*"
    private const val WSPC_LPARENS = "$WSPC[(]*$WSPC"
    private const val WSPC_LPAREN_SIGNED = "$WSPC([-+]?[(])*$WSPC"
    private const val WSPC_RPARENS = "$WSPC[)]*$WSPC"
    private const val SIGNED_DEC_FLOAT = "(?:[-+]?(?:[0-9]+(\\.[0-9]*)?|\\.[0-9]+))"
    private const val OPTIONAL_E = "(?:e[+-]?[0-9]+)?"

    private const val HEX_CHARS = "([a-f]|[A-F]|\\d)+((_|'|`)([a-f]|[A-F]|\\d)+)*"
    private const val DEC_CHARS = "\\d+((_|'|`)\\d+)*"
    private const val OCT_CHARS = "[0-7]+((_|'|`)[0-7]+)*"
    private const val BIN_CHARS = "[0-1]+((_|'|`)[0-1]+)*"
    private const val UINT_SUFFIXES = "[uU]?[lL]{0,2}"

    /**
     * .NET's `\d` and `\s` are Unicode; `UNICODE_CHARACTER_CLASS` gives java.util.regex the same meaning. Android's
     * regex engine (ICU) rejects that flag with an IllegalArgumentException but is Unicode-aware for `\d` and `\s`
     * without it, so the pattern is compiled again without the flag there (found by the instrumented paste tests).
     */
    private fun fullMatch(pattern: String): Pattern {
        val source = "\\A(?:$pattern)\\z"
        return try {
            Pattern.compile(source, Pattern.UNICODE_CHARACTER_CLASS)
        } catch (e: IllegalArgumentException) {
            Pattern.compile(source)
        }
    }

    private val standardPatterns = listOf(fullMatch(WSPC + SIGNED_DEC_FLOAT + OPTIONAL_E + WSPC))
    private val scientificPatterns = listOf(
        fullMatch("($WSPC[-+]?)|($WSPC_LPAREN_SIGNED)$SIGNED_DEC_FLOAT$OPTIONAL_E$WSPC_RPARENS"),
    )
    private val programmerPatterns = listOf(
        listOf( // Hex
            fullMatch("$WSPC_LPARENS(0[xX])?$HEX_CHARS$UINT_SUFFIXES$WSPC_RPARENS"),
            fullMatch("$WSPC_LPARENS${HEX_CHARS}[hH]?$WSPC_RPARENS"),
        ),
        listOf( // Dec
            fullMatch("$WSPC_LPARENS[-+]?$DEC_CHARS[lL]{0,2}$WSPC_RPARENS"),
            fullMatch("$WSPC_LPARENS(0[nN])?$DEC_CHARS$UINT_SUFFIXES$WSPC_RPARENS"),
        ),
        listOf( // Oct
            fullMatch("$WSPC_LPARENS(0[otOT])?$OCT_CHARS$UINT_SUFFIXES$WSPC_RPARENS"),
        ),
        listOf( // Bin
            fullMatch("$WSPC_LPARENS(0[byBY])?$BIN_CHARS$UINT_SUFFIXES$WSPC_RPARENS"),
            fullMatch("$WSPC_LPARENS${BIN_CHARS}[bB]?$WSPC_RPARENS"),
        ),
    )
    private val converterPatterns = listOf(fullMatch(WSPC + SIGNED_DEC_FLOAT + WSPC))

    /** `NavCategoryStates.GetGroupType` for the modes the manifest lists. */
    fun groupTypeOf(mode: ViewMode): CategoryGroupType = when (mode) {
        ViewMode.None -> CategoryGroupType.None
        ViewMode.Standard, ViewMode.Scientific, ViewMode.Graphing, ViewMode.Programmer, ViewMode.Date -> CategoryGroupType.Calculator
        else -> CategoryGroupType.Converter
    }

    fun isErrorMessage(message: String): Boolean = message == PASTE_ERROR_STRING

    fun validatePasteExpression(
        pastedText: String,
        mode: ViewMode,
        programmerNumberBase: NumberBase,
        bitLengthType: BitLength,
        settings: LocalizationSettings,
    ): String = validatePasteExpression(pastedText, mode, groupTypeOf(mode), programmerNumberBase, bitLengthType, settings)

    fun validatePasteExpression(
        pastedText: String,
        mode: ViewMode,
        modeType: CategoryGroupType,
        programmerNumberBase: NumberBase,
        bitLengthType: BitLength,
        settings: LocalizationSettings,
    ): String {
        if (pastedText.length > MAX_PASTEABLE_LENGTH) return PASTE_ERROR_STRING

        val englishString = settings.getEnglishValueFromLocalizedDigits(pastedText)
        var pasteExpression = removeUnwantedCharsFromString(englishString, settings)
        if (pasteExpression.isNotEmpty() && pasteExpression.last() == '=') pasteExpression = pasteExpression.dropLast(1)

        if (mode == ViewMode.Scientific && pasteExpression.none { it in '0'..'9' }) return PASTE_ERROR_STRING

        var operands = extractOperands(pasteExpression, mode)
        if (operands.isEmpty()) return PASTE_ERROR_STRING

        if (modeType == CategoryGroupType.Converter) operands = listOf(pasteExpression)

        if (!expressionRegExMatch(operands, mode, modeType, programmerNumberBase, bitLengthType)) return PASTE_ERROR_STRING
        return pastedText
    }

    fun extractOperands(pasteExpression: String, mode: ViewMode): List<String> {
        val operands = ArrayList<String>()
        var lastIndex = 0
        var haveOperator = false
        var startExpCounting = false
        var startOfExpression = true
        var isPreviousOpenParen = false
        var isPreviousOperator = false

        val validCharacterSet = when (mode) {
            ViewMode.Standard -> VALID_STANDARD
            ViewMode.Scientific -> VALID_SCIENTIFIC
            ViewMode.Programmer -> VALID_PROGRAMMER
            else -> VALID_BASIC
        }

        var expLength = 0
        for (i in pasteExpression.indices) {
            val currentChar = pasteExpression[i]
            if (validCharacterSet.indexOf(currentChar) < 0) continue

            if (operands.size >= MAX_OPERAND_COUNT) return emptyList()

            if (currentChar in '0'..'9') {
                if (startExpCounting) {
                    expLength++
                    if (expLength > MAX_EXPONENT_LENGTH) return emptyList()
                }
                isPreviousOperator = false
            } else if (currentChar == 'e') {
                if (mode != ViewMode.Programmer) startExpCounting = true
                isPreviousOperator = false
            } else if (currentChar == '+' || currentChar == '-' || currentChar == '*' || currentChar == '/' || currentChar == '^' || currentChar == '%') {
                if (currentChar == '+' || currentChar == '-') {
                    if (isPreviousOpenParen || startOfExpression || isPreviousOperator ||
                        (mode != ViewMode.Programmer && !(i != 0 && pasteExpression[i - 1] != 'e'))
                    ) {
                        isPreviousOperator = false
                        continue
                    }
                }
                startExpCounting = false
                expLength = 0
                haveOperator = true
                isPreviousOperator = true
                operands.add(pasteExpression.substring(lastIndex, i))
                lastIndex = i + 1
            } else {
                isPreviousOperator = false
            }

            isPreviousOpenParen = currentChar == '('
            startOfExpression = false
        }

        if (!haveOperator) return listOf(pasteExpression)
        operands.add(pasteExpression.substring(lastIndex))
        return operands
    }

    fun expressionRegExMatch(
        operands: List<String>,
        mode: ViewMode,
        modeType: CategoryGroupType,
        programmerNumberBase: NumberBase,
        bitLengthType: BitLength,
    ): Boolean {
        if (operands.isEmpty()) return false

        val patterns: List<Pattern> = when {
            mode == ViewMode.Standard -> standardPatterns
            mode == ViewMode.Scientific -> scientificPatterns
            mode == ViewMode.Programmer -> programmerPatterns[programmerNumberBase.code - NumberBase.Hex.code] // IndexOutOfBounds for Unknown, as upstream
            modeType == CategoryGroupType.Converter -> converterPatterns
            else -> emptyList()
        }

        val max = getMaxOperandLengthAndValue(mode, modeType, programmerNumberBase, bitLengthType)
        var expMatched = true

        for (operand in operands) {
            val operandMatched = patterns.any { it.matcher(operand).find() }
            if (operandMatched) {
                val isNegativeValue = operand.isNotEmpty() && operand[0] == '-'
                val operandValue = sanitizeOperand(operand)

                if (operandLength(operandValue, mode, modeType, programmerNumberBase) > max.maxLength) {
                    expMatched = false
                    break
                }

                if (max.maxValue != 0UL) {
                    val operandAsULL = tryOperandToULL(operandValue, programmerNumberBase)
                    if (operandAsULL == null) {
                        expMatched = false
                        break
                    }
                    val isOverflow = operandAsULL > max.maxValue
                    val isMaxNegativeValue = operandAsULL - 1UL == max.maxValue
                    if (isOverflow && !(isNegativeValue && isMaxNegativeValue)) {
                        expMatched = false
                        break
                    }
                }
            }
            expMatched = expMatched && operandMatched
        }
        return expMatched
    }

    /**
     * @throws IllegalArgumentException for a programmer base or bit length that is unknown, where upstream computes with
     * a zero divisor or an unsigned underflow (its result is undefined there)
     */
    fun getMaxOperandLengthAndValue(
        mode: ViewMode,
        modeType: CategoryGroupType,
        programmerNumberBase: NumberBase,
        bitLengthType: BitLength,
    ): MaxOperandLengthAndValue {
        if (mode == ViewMode.Standard) return MaxOperandLengthAndValue(MAX_STANDARD_OPERAND_LENGTH.toLong(), 0UL)
        if (mode == ViewMode.Scientific) return MaxOperandLengthAndValue(MAX_SCIENTIFIC_OPERAND_LENGTH.toLong(), 0UL)
        if (mode == ViewMode.Programmer) {
            require(bitLengthType != BitLength.Unknown) { "programmer limits need a bit length" }
            val bitLength = bitLengthType.bits
            val bitsPerDigit = when (programmerNumberBase) {
                NumberBase.Bin -> ln(2.0) / ln(2.0)
                NumberBase.Oct -> ln(8.0) / ln(2.0)
                NumberBase.Dec -> ln(10.0) / ln(2.0)
                NumberBase.Hex -> ln(16.0) / ln(2.0)
                NumberBase.Unknown -> throw IllegalArgumentException("programmer limits need a number base")
            }
            val signBit = if (programmerNumberBase == NumberBase.Dec) 1 else 0
            val maxLength = ceil((bitLength - signBit) / bitsPerDigit).toLong()
            val maxValue = ULong.MAX_VALUE shr (MAX_PROGRAMMER_BIT_LENGTH - (bitLength - signBit))
            return MaxOperandLengthAndValue(maxLength, maxValue)
        }
        if (modeType == CategoryGroupType.Converter) return MaxOperandLengthAndValue(MAX_CONVERTER_INPUT_LENGTH.toLong(), 0UL)
        return MaxOperandLengthAndValue(0, 0UL)
    }

    fun sanitizeOperand(operand: String): String = removeChars(operand, "'_`()-+")

    fun tryOperandToULL(operand: String, numberBase: NumberBase): ULong? {
        if (operand.isEmpty() || operand[0] == '-') return null
        val intBase = when (numberBase) {
            NumberBase.Hex -> 16
            NumberBase.Oct -> 8
            NumberBase.Bin -> 2
            else -> 10
        }
        return tryParseLeadingDigits(operand, intBase)
    }

    /** .NET's `char.IsWhiteSpace`: Unicode space, line and paragraph separators, U+0009 to U+000D and U+0085. */
    private fun isDotNetWhiteSpace(c: Char): Boolean = Character.isSpaceChar(c) || c in '\u0009'..'\u000D' || c == '\u0085'

    private fun tryParseLeadingDigits(operand: String, intBase: Int): ULong? {
        var index = 0
        while (index < operand.length && isDotNetWhiteSpace(operand[index])) index++

        if (index + 1 < operand.length && operand[index] == '0') {
            val prefix = operand[index + 1].uppercaseChar()
            val hasRadixPrefix = (intBase == 16 && prefix == 'X') ||
                (intBase == 10 && prefix == 'N') ||
                (intBase == 8 && (prefix == 'O' || prefix == 'T')) ||
                (intBase == 2 && (prefix == 'B' || prefix == 'Y'))
            val firstDigit = if (index + 2 < operand.length) hexValue(operand[index + 2]) else -1
            if (hasRadixPrefix && firstDigit >= 0 && firstDigit < intBase) index += 2
        }

        var value = 0UL
        var digitCount = 0
        while (index < operand.length) {
            val digit = hexValue(operand[index])
            if (digit < 0 || digit >= intBase) break
            // checked((value * base) + digit): any overflow of the multiplication or of the addition gives null
            val limit = ULong.MAX_VALUE / intBase.toULong()
            if (value > limit) return null
            val product = value * intBase.toULong()
            val sum = product + digit.toULong()
            if (sum < product) return null
            value = sum
            index++
            digitCount++
        }
        return if (digitCount == 0) null else value
    }

    private fun hexValue(c: Char): Int = when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> c - 'a' + 10
        in 'A'..'F' -> c - 'A' + 10
        else -> -1
    }

    fun operandLength(operand: String, mode: ViewMode, modeType: CategoryGroupType, programmerNumberBase: NumberBase): Long {
        if (modeType == CategoryGroupType.Converter) return operand.length.toLong()
        return when (mode) {
            ViewMode.Standard, ViewMode.Scientific -> standardScientificOperandLength(operand)
            ViewMode.Programmer -> programmerOperandLength(operand, programmerNumberBase)
            else -> 0
        }
    }

    fun standardScientificOperandLength(operand: String): Long {
        val hasDecimal = operand.contains('.')
        var length = operand.length
        if (hasDecimal && length >= 2) {
            length -= if (operand[0] == '0' && operand[1] == '.') 2 else 1
        }
        val exponentPos = operand.indexOf('e')
        if (exponentPos >= 0) length -= operand.length - exponentPos
        return length.toLong()
    }

    fun programmerOperandLength(operand: String, numberBase: NumberBase): Long {
        val prefixes = ArrayList<String>()
        val suffixes = ArrayList<String>()
        when (numberBase) {
            NumberBase.Bin -> { prefixes.addAll(listOf("0B", "0Y")); suffixes.add("B") }
            NumberBase.Dec -> prefixes.addAll(listOf("-", "0N"))
            NumberBase.Oct -> prefixes.addAll(listOf("0T", "0O"))
            NumberBase.Hex -> { prefixes.add("0X"); suffixes.add("H") }
            NumberBase.Unknown -> return 0
        }
        suffixes.addAll(listOf("ULL", "UL", "LL", "U", "L"))

        val operandUpper = operand.uppercase(java.util.Locale.ROOT)
        var len = operand.length
        for (suffix in suffixes) {
            if (len < suffix.length) continue
            if (operandUpper.endsWith(suffix)) { len -= suffix.length; break }
        }
        for (prefix in prefixes) {
            if (len < prefix.length) continue
            if (operandUpper.startsWith(prefix)) { len -= prefix.length; break }
        }
        return len.toLong()
    }

    fun removeUnwantedCharsFromString(input: String, settings: LocalizationSettings): String =
        removeChars(settings.removeGroupSeparators(input), UNWANTED)

    /** `' '`, `,`, `"`, currency symbols (165, 164, 8373, `$`, 8353, 8361, 8362, 8358, 8377, 163, 8364), bidi marks 8234 to 8237 and 160. */
    private val UNWANTED = buildString {
        append(" ,\"")
        for (c in intArrayOf(165, 164, 8373)) append(c.toChar())
        append('$')
        for (c in intArrayOf(8353, 8361, 8362, 8358, 8377, 163, 8364, 8234, 8235, 8236, 8237, 160)) append(c.toChar())
    }

    private fun removeChars(input: String, charsToRemove: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) if (charsToRemove.indexOf(ch) < 0) sb.append(ch)
        return sb.toString()
    }
}
