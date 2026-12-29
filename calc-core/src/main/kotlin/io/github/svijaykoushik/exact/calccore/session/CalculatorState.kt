// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/Calculator.ViewModels/StandardCalculatorViewModel.cs, src/Calculator.ViewModels/HistoryViewModel.cs

package io.github.svijaykoushik.exact.calccore.session

/** The calculators of this version: `ViewMode.Standard`, `ViewMode.Scientific` and `ViewMode.Programmer`. */
enum class SessionMode { Standard, Scientific, Programmer }

/** The number base of the programmer calculator (`NumberBase`); [base] is the radix itself. */
enum class Radix(val base: Int) { Hexadecimal(16), Decimal(10), Octal(8), Binary(2) }

/** The word of the programmer calculator (`BitLength`): QWORD, DWORD, WORD, BYTE. */
enum class WordSize(val bits: Int) { QWord(64), DWord(32), Word(16), Byte(8) }

/** The current value written in each radix, grouped and with the locale's digits; all empty when there is no value. */
data class RadixRenderings(val hexadecimal: String = "", val decimal: String = "", val octal: String = "", val binary: String = "")

/** The angle unit the scientific functions use. */
enum class AngleMode { Degrees, Radians, Grads }

/** One finished calculation, with the digits of the session's locale. */
data class HistoryEntry(val expression: String, val result: String)

/**
 * What a screen shows. [primaryText] and [expressionText] use the locale's digits and separators; [copyText] is the
 * value for the clipboard (ASCII digits, no group separators). [memory] and [history] are newest first.
 *
 * The last five members are the programmer calculator's: [radix], [wordSize], the four [radixRenderings], the [bits]
 * of the value in the word (index 0 is the least significant bit) and the [enabledDigits] the radix allows. Outside
 * programmer mode they are neutral: decimal, QWORD, empty renderings, no bits, the ten decimal digits.
 */
data class CalculatorState(
    val mode: SessionMode,
    val primaryText: String,
    val expressionText: String,
    val isError: Boolean,
    val openParentheses: Int,
    val memory: List<String>,
    val history: List<HistoryEntry>,
    val angleMode: AngleMode,
    val isExponentialFormat: Boolean,
    val maxDigitsReached: Boolean,
    val copyText: String,
    val canClearEntry: Boolean = false,
    val radix: Radix = Radix.Decimal,
    val wordSize: WordSize = WordSize.QWord,
    val radixRenderings: RadixRenderings = RadixRenderings(),
    val bits: List<Boolean> = emptyList(),
    val enabledDigits: Set<Key> = Key.decimalDigits,
)

/** The outcome of [CalculatorSession.paste]. */
data class PasteResult(val accepted: Boolean, val state: CalculatorState)
