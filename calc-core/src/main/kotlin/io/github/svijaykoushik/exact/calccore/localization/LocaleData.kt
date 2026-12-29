package io.github.svijaykoushik.exact.calccore.localization

/**
 * The locale values the calculator text depends on: what upstream's `LocalizationSettings` reads from Windows
 * (`DecimalFormatter`, `GetLocaleInfoEx`) and keeps in its fields.
 *
 * @property digits the ten digit symbols, for 0 to 9
 * @property grouping the grouping string, sizes separated by `;` and ending in `0` (`3;0`, `3;2;0`, `0;0`)
 */
data class LocaleData(
    val resolvedName: String = "en-US",
    val digits: List<Char> = ('0'..'9').toList(),
    val decimalSeparator: Char = '.',
    val groupSeparator: Char = ',',
    val grouping: String = "3;0",
    val listSeparator: String = ",",
) {
    init {
        require(digits.size == 10) { "digits must have 10 symbols, has ${digits.size}" }
    }

    companion object {
        /** The Microsoft fallback of `LocalizationSettings` when it has no formatter: en-US. */
        val EN_US = LocaleData()
    }
}
