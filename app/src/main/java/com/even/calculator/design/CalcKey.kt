package com.even.calculator.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.even.designsystem.theme.EvenTheme
import com.even.calculator.haptics.Pulse
import com.even.calculator.haptics.pulsing
import com.even.calculator.sounds.Sound
import com.even.calculator.sounds.sound

/**
 * The pulse of a key by its role. Two keys differ from their role and pass their own: backspace (clear role, but
 * it takes back one digit) gives the tick, and MC (memory role, but it empties the memory) the long buzz.
 */
internal fun KeyRole.pulse(): Pulse = if (this == KeyRole.Clear) Pulse.Destructive else Pulse.Tap

/**
 * A compact chip-height action key for the Standard mode scrollable bar.
 * Its visual surface is [CalcDimens.ActionChipHeight] tall inside a >= 48 dp touch target.
 */
@Composable
internal fun ActionChip(
    description: String,
    role: KeyRole,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    testTag: String? = null,
    pulse: Pulse = role.pulse(),
    sound: Sound = pulse.sound(),
) {
    val colors = keyColors(role, MaterialTheme.colorScheme, EvenTheme.colors, selected)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = CalcDimens.KeyMinSize, minHeight = CalcDimens.KeyMinSize)
            .clickable(enabled = enabled, role = Role.Button, onClick = pulsing(pulse, sound, onClick))
            .alpha(if (enabled) 1f else 0.38f)
            .semantics {
                contentDescription = description
                this.selected = selected
            }
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Surface(
            shape = RoundedCornerShape(CalcDimens.ActionChipCorner),
            color = colors.container,
            contentColor = colors.content,
            border = colors.border?.let { BorderStroke(if (selected) 2.dp else 1.dp, it) },
            modifier = Modifier.height(CalcDimens.ActionChipHeight).defaultMinSize(minWidth = CalcDimens.KeyMinSize),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.content,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** One key of the calculator: a rounded surface in the colors of its [role], at least 48 dp by 48 dp. */
@Composable
internal fun CalcKey(
    description: String,
    role: KeyRole,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    icon: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    testTag: String? = null,
    minWidth: Dp = CalcDimens.KeyMinSize,
    pulse: Pulse = role.pulse(),
    sound: Sound = pulse.sound(),
) {
    val colors = keyColors(role, MaterialTheme.colorScheme, EvenTheme.colors, selected)
    Surface(
        onClick = pulsing(pulse, sound, onClick),
        enabled = enabled,
        shape = RoundedCornerShape(CalcDimens.KeyCorner),
        color = colors.container,
        contentColor = colors.content,
        border = colors.border?.let { BorderStroke(if (selected) 2.dp else 1.dp, it) },
        modifier = modifier
            .defaultMinSize(minWidth = minWidth, minHeight = CalcDimens.KeyMinSize)
            .heightIn(min = LocalKeyHeight.current)
            .alpha(if (enabled) 1f else 0.38f)
            .semantics {
                contentDescription = description
                this.selected = selected
            }
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (icon != null) {
                icon()
            } else if (label != null) {
                val labelStyle = when (role) {
                        // operator glyphs are small in the theme font; give them a heavier, larger style
                        KeyRole.Operator, KeyRole.Equals -> MaterialTheme.typography.headlineLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        KeyRole.Digit -> MaterialTheme.typography.headlineMedium
                        else -> MaterialTheme.typography.titleMedium
                }
                Text(
                    text = label,
                    style = labelStyle,
                    color = colors.content,
                    maxLines = 1,
                    softWrap = false,
                    // a long label (mod, 10^x) shrinks to the width of its key instead of being cut
                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = labelStyle.fontSize),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
