package io.github.svijaykoushik.exact.calccore.localization

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

/**
 * Builds [LocaleData] from `java.util` and `java.text` (the JDK's or Android's locale data, not Windows'; see the
 * design of change formatting-localization). Anything it cannot read stays at the en-US default.
 */
object JvmLocaleProvider {
    fun localeData(locale: Locale): LocaleData {
        val fallback = LocaleData.EN_US
        val symbols = try { DecimalFormatSymbols.getInstance(locale) } catch (e: RuntimeException) { return fallback }
        val zero = symbols.zeroDigit
        val digits = (0..9).map { zero + it }
        return LocaleData(
            resolvedName = locale.toLanguageTag().let { if (it.isEmpty() || it == "und") fallback.resolvedName else it },
            digits = digits,
            decimalSeparator = symbols.decimalSeparator,
            groupSeparator = symbols.groupingSeparator,
            grouping = groupingOf(locale) ?: fallback.grouping,
            listSeparator = fallback.listSeparator,
        )
    }

    /**
     * `3;0` for the usual primary group of three, `0;0` when the locale does not group. `java.text.DecimalFormat` has one
     * grouping size only, so a secondary size (`3;2;0`, Indian grouping) cannot be read here: a shell that has the
     * platform's ICU data supplies its own [LocaleData] for those locales.
     */
    internal fun groupingOf(locale: Locale): String? = (NumberFormat.getInstance(locale) as? DecimalFormat)?.let { groupingOf(it) }

    internal fun groupingOf(format: DecimalFormat): String =
        if (!format.isGroupingUsed || format.groupingSize <= 0) "0;0" else "${format.groupingSize};0"
}
