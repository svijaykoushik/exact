package com.even.calculator.design

import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.sp
import com.even.calculator.R
import com.even.calculator.calccore.session.SessionMode

/** Standard, Scientific and Programmer, nothing else in this version. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModeSwitcher(mode: SessionMode, onMode: (SessionMode) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.mode_switcher)
    SingleChoiceSegmentedButtonRow(modifier = modifier.semantics { contentDescription = label }) {
        val modes = SessionMode.values()
        modes.forEachIndexed { index, m ->
            SegmentedButton(
                selected = m == mode,
                onClick = { onMode(m) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                modifier = Modifier.testTag("mode-${m.name.lowercase()}"),
            ) {
                Text(
                    stringResource(
                        when (m) {
                            SessionMode.Standard -> R.string.mode_standard
                            SessionMode.Scientific -> R.string.mode_scientific
                            SessionMode.Programmer -> R.string.mode_programmer
                        },
                    ),
                    // three labels share one row: one line each, shrinking at a large font scale instead of breaking a word
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize),
                )
            }
        }
    }
}
