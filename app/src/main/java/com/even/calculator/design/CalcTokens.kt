package com.even.calculator.design

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.even.designsystem.theme.EvenColors
import kotlin.math.pow

/**
 * Calculator tokens the Even Design System 1.0.0 does not have (spacing, shapes, key sizes, key roles); see
 * docs/design-system-gaps.md. Colors are never defined here: they are read from [EvenColors] and the Material
 * color scheme the design system fills.
 */
internal object CalcDimens {
    val KeyMinSize: Dp = 48.dp
    val KeyHeight: Dp = 60.dp
    val ActionChipHeight: Dp = 36.dp
    val ActionChipCorner: Dp = 12.dp
    val KeyGap: Dp = 8.dp
    val KeyCorner: Dp = 16.dp
    val ScreenPadding: Dp = 16.dp
    val PanelWidth: Dp = 320.dp
    const val WideWindowDp = 600

    /** A bit toggle of the programmer calculator: 40 dp wide so that eight fit a 360 dp phone, 48 dp tall (docs/design-system-gaps.md). */
    val BitWidth: Dp = 40.dp
    val BitHeight: Dp = 48.dp
    val BitGroupGap: Dp = 4.dp
}

internal enum class KeyRole { Digit, Operator, Function, Equals, Clear, Memory, Toggle }

/** Container, content and an optional border of a key. */
internal data class KeyColors(val container: Color, val content: Color, val border: Color?)

/** WCAG 2 contrast ratio of two opaque colors. */
internal fun contrastRatio(a: Color, b: Color): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

private fun relativeLuminance(c: Color): Double {
    fun channel(v: Float): Double {
        val x = v.toDouble()
        return if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
}

/**
 * The colors of a key role. Operators use the primary color with `onPrimary`; the pending operator is shown selected
 * with the primary container and a primary border. The equals key uses the secondary color with whichever of
 * `onSecondary` and the ink has the higher contrast with it (the design system's `onSecondary` on the light amber
 * is 3.1 to 1).
 */
internal fun keyColors(role: KeyRole, scheme: ColorScheme, even: EvenColors, selected: Boolean = false): KeyColors = when (role) {
    KeyRole.Operator ->
        if (selected) KeyColors(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.primary)
        else KeyColors(scheme.primary, scheme.onPrimary, null)
    KeyRole.Digit -> KeyColors(even.surfaceElevated, even.ink, null)
    KeyRole.Function -> KeyColors(even.card, even.ink, even.outline)
    KeyRole.Equals -> KeyColors(scheme.secondary, betterContent(scheme.secondary, scheme.onSecondary, even.ink), null)
    KeyRole.Clear -> KeyColors(even.terracottaSoft, even.ink, null)
    KeyRole.Memory -> KeyColors(even.amberSoft, even.ink, null)
    KeyRole.Toggle ->
        if (selected) KeyColors(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.primary)
        else KeyColors(even.card, even.ink, even.outline)
}

private fun betterContent(container: Color, first: Color, second: Color): Color =
    if (contrastRatio(first, container) >= contrastRatio(second, container)) first else second

/** The height of the keys below this point; the scientific keypad makes them lower so that every key fits a phone in portrait. */
internal val LocalKeyHeight = androidx.compose.runtime.compositionLocalOf { CalcDimens.KeyHeight }
