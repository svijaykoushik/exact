package io.github.svijaykoushik.exact.units

import io.github.svijaykoushik.exact.calccore.localization.LocalizationSettings

private val ENGINE_TEXT = Regex("""(-?)(\d+)(\.(\d*))?(e[+-]\d+)?""")

/**
 * The converter engine's ungrouped text (`-1234.5`, `5.`, `1.000000e+18`) as the display shows it: the integer part
 * grouped by the locale's grouping, the locale's decimal separator and digit symbols. Text of another shape is only
 * given the locale's digits.
 */
internal fun localizedConverterText(text: String, settings: LocalizationSettings): String {
    val m = ENGINE_TEXT.matchEntire(text) ?: return settings.localizeDisplayValue(text)
    val sign = m.groupValues[1]
    val whole = groupDigits(m.groupValues[2], settings.getNumberGroupingStr(), settings.getNumberGroupingSeparatorStr())
    val fraction = if (m.groups[3] != null) settings.getDecimalSeparatorStr() + m.groupValues[4] else ""
    return settings.localizeDisplayValue(sign + whole + fraction + m.groupValues[5])
}

/**
 * Groups [digits] from the right. [grouping] is the Windows grouping string: sizes separated by `;`, the last one 0
 * when the size before it repeats (`3;0`, `3;2;0`); without the 0 only the listed groups are made (`3`), and `0` alone
 * does not group.
 */
internal fun groupDigits(digits: String, grouping: String, separator: String): String {
    val sizes = grouping.split(';').mapNotNull { it.trim().toIntOrNull() }
    if (sizes.isEmpty() || sizes[0] <= 0) return digits
    var size = sizes[0]
    var index = 0
    var repeat = false
    var end = digits.length
    val parts = ArrayDeque<String>()
    while (size > 0 && end > size) {
        parts.addFirst(digits.substring(end - size, end))
        end -= size
        if (!repeat) {
            if (index + 1 < sizes.size) {
                index++
                if (sizes[index] == 0) repeat = true else size = sizes[index]
            } else {
                size = 0
            }
        }
    }
    parts.addFirst(digits.substring(0, end))
    return parts.joinToString(separator)
}
