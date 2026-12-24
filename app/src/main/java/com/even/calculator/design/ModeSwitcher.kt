package com.even.calculator.design

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.even.calculator.R
import com.even.calculator.shell.AppMode

/** Standard, Scientific, Programmer and Converter, nothing else in this version. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModeSwitcher(mode: AppMode, onMode: (AppMode) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.mode_switcher)
    SingleChoiceSegmentedButtonRow(modifier = modifier.semantics { contentDescription = label }) {
        val modes = AppMode.values()
        modes.forEachIndexed { index, m ->
            SegmentedButton(
                selected = m == mode,
                onClick = { onMode(m) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                modifier = Modifier.testTag("mode-${m.name.lowercase()}"),
                // four labels share one row: no check icon (the selected container shows it, and the semantics say it) and a small padding
                icon = {},
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                Text(
                    stringResource(
                        when (m) {
                            AppMode.Standard -> R.string.mode_standard
                            AppMode.Scientific -> R.string.mode_scientific
                            AppMode.Programmer -> R.string.mode_programmer
                            AppMode.Converter -> R.string.mode_converter
                        },
                    ),
                    // four labels share one row: one line each, shrinking at a large font scale instead of breaking a word
                    maxLines = 1,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 13.sp, stepSize = 0.5.sp),
                )
            }
        }
    }
}
