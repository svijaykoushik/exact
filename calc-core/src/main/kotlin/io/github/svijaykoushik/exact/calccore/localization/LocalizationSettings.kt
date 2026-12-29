// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: src/Calculator.ViewModels/Common/LocalizationSettings.cs

package io.github.svijaykoushik.exact.calccore.localization

/**
 * The pure part of `LocalizationSettings`: digit symbols, separators and the conversions between localized and ASCII
 * digits. Fonts, flow direction, date formatters, calendar, first day of week and currency fields are not here; and
 * there is no process-wide instance, callers pass the settings they use.
 */
class LocalizationSettings(private val data: LocaleData = LocaleData.EN_US) {
    private val hexSymbols = charArrayOf('A', 'B', 'C', 'D', 'E', 'F')

    fun getLocaleName(): String = data.resolvedName

    fun isDigitEnUsSetting(): Boolean = getDigitSymbolFromEnUsDigit('0') == '0'

    /** `GetEnglishValueFromLocalizedDigits`: unchanged for `en-US`; otherwise localized digits and the decimal separator become ASCII. */
    fun getEnglishValueFromLocalizedDigits(localizedString: String): String {
        if (data.resolvedName == "en-US") return localizedString
        val sb = StringBuilder(localizedString.length)
        for (ch in localizedString) {
            var result = ch
            if (!isEnUsDigit(ch)) {
                val index = data.digits.indexOf(ch)
                if (index >= 0) result = '0' + index
            }
            if (result == data.decimalSeparator) result = '.'
            sb.append(result)
        }
        return sb.toString()
    }

    /** `RemoveGroupSeparators`: removes spaces and the group separator. */
    fun removeGroupSeparators(source: String): String {
        val sb = StringBuilder(source.length)
        for (c in source) if (c != ' ' && c != data.groupSeparator) sb.append(c)
        return sb.toString()
    }

    fun getDecimalSeparator(): Char = data.decimalSeparator
    fun getNumberGroupSeparator(): Char = data.groupSeparator
    fun getListSeparator(): String = data.listSeparator
    fun getDecimalSeparatorStr(): String = data.decimalSeparator.toString()
    fun getNumberGroupingSeparatorStr(): String = data.groupSeparator.toString()
    fun getNumberGroupingStr(): String = data.grouping

    /** @throws IllegalArgumentException when [digitSymbol] is not `0` to `9` (upstream: `ArgumentOutOfRangeException`) */
    fun getDigitSymbolFromEnUsDigit(digitSymbol: Char): Char {
        val digit = digitSymbol - '0'
        require(digit in 0..9) { "not an ASCII digit: $digitSymbol" }
        return data.digits[digit]
    }

    fun isEnUsDigit(digit: Char): Boolean = digit in '0'..'9'
    fun isLocalizedDigit(digit: Char): Boolean = data.digits.contains(digit)
    fun isLocalizedHexDigit(digit: Char): Boolean = isLocalizedDigit(digit) || hexSymbols.contains(digit)

    /** `LocalizeDisplayValue`: replaces ASCII digits by the locale's symbols. */
    fun localizeDisplayValue(stringToLocalize: String): String {
        if (isDigitEnUsSetting()) return stringToLocalize
        val sb = StringBuilder(stringToLocalize.length)
        for (ch in stringToLocalize) sb.append(if (isEnUsDigit(ch)) getDigitSymbolFromEnUsDigit(ch) else ch)
        return sb.toString()
    }
}
