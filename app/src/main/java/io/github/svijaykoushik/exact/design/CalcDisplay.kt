package io.github.svijaykoushik.exact.design

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.svijaykoushik.exact.R
import io.github.svijaykoushik.designsystem.theme.EvenTheme
import io.github.svijaykoushik.exact.haptics.pulsing

/** A one-line text that shrinks to fit down to [minSize] and then scrolls horizontally, showing its end. */
@Composable
internal fun FitText(text: String, style: TextStyle, minSize: Float, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        val available = constraints.maxWidth
        val size = remember(text, available, style) {
            var s = style.fontSize.value
            while (s > minSize && measurer.measure(text, style.copy(fontSize = s.sp), softWrap = false, maxLines = 1).size.width > available) s -= 2f
            s
        }
        val scroll = rememberScrollState()
        LaunchedEffect(text, size) { scroll.scrollTo(scroll.maxValue) }
        Text(
            text = text,
            style = style.copy(fontSize = size.sp),
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.horizontalScroll(scroll),
        )
    }
}

/** The expression line over the primary line. Long press offers copy and paste; a screen reader reads one element. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CalcDisplay(
    primary: String,
    expression: String,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier,
    primarySize: androidx.compose.ui.unit.TextUnit = 44.sp,
    corner: (@Composable () -> Unit)? = null,
) {
    var menu by remember { mutableStateOf(false) }
    val description = stringResource(R.string.display_description, primary) +
        (if (expression.isNotBlank()) stringResource(R.string.display_expression_description, expression) else "")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = {}, onLongClick = { menu = true })
            .padding(horizontal = CalcDimens.ScreenPadding, vertical = 8.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            }
            .testTag("display"),
    ) {
        // the lines sit at the bottom, next to the keys; the corner control (history) at the top right
        Column(modifier = Modifier.align(Alignment.BottomEnd).fillMaxWidth()) {
            FitText(
                text = expression.ifEmpty { " " },
                style = MaterialTheme.typography.titleMedium,
                minSize = 14f,
                color = EvenTheme.colors.inkMuted,
                modifier = Modifier.testTag("expression"),
            )
            FitText(
                text = primary,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = primarySize),
                minSize = 24f,
                color = EvenTheme.colors.ink,
                modifier = Modifier.testTag("primary"),
            )
        }
        if (corner != null) Box(modifier = Modifier.align(Alignment.TopEnd)) { corner() }
        // anchored at the right end of the display, where the number is, and not at its start
        Box(modifier = Modifier.align(Alignment.BottomEnd)) {
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.display_copy)) }, onClick = pulsing { menu = false; onCopy() })
                DropdownMenuItem(text = { Text(stringResource(R.string.display_paste)) }, onClick = pulsing { menu = false; onPaste() })
            }
        }
    }
}
