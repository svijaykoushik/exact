package io.github.svijaykoushik.exact.localization

import android.icu.text.DecimalFormat
import android.icu.text.DecimalFormatSymbols
import android.icu.text.NumberFormat
import io.github.svijaykoushik.exact.calccore.localization.LocaleData
import java.util.Locale

/**
 * Builds [LocaleData] from Android's `android.icu.text` APIs, which expose both primary and secondary grouping sizes
 * (for example `3;2;0` for Indian grouping) and ICU regional/numbering extensions.
 */
internal object AndroidLocaleProvider {
    fun localeData(locale: Locale): LocaleData {
        val fallback = LocaleData.EN_US
        val symbols = try {
            DecimalFormatSymbols.getInstance(locale)
        } catch (_: RuntimeException) {
            return fallback
        }
        val zero = symbols.zeroDigit
        val digits = (0..9).map { zero + it }
        val format = try {
            NumberFormat.getInstance(locale) as? DecimalFormat
        } catch (_: RuntimeException) {
            null
        }
        return LocaleData(
            resolvedName = locale.toLanguageTag().let { if (it.isEmpty() || it == "und") fallback.resolvedName else it },
            digits = digits,
            decimalSeparator = symbols.decimalSeparator,
            groupSeparator = symbols.groupingSeparator,
            grouping = format?.let(::groupingOf) ?: fallback.grouping,
            listSeparator = fallback.listSeparator,
        )
    }

    internal fun groupingOf(format: DecimalFormat): String =
        groupingOf(format.isGroupingUsed, format.groupingSize, format.secondaryGroupingSize)

    internal fun groupingOf(isGroupingUsed: Boolean, groupingSize: Int, secondaryGroupingSize: Int): String = when {
        !isGroupingUsed || groupingSize <= 0 -> "0;0"
        secondaryGroupingSize > 0 && secondaryGroupingSize != groupingSize -> "$groupingSize;$secondaryGroupingSize;0"
        else -> "$groupingSize;0"
    }
}
