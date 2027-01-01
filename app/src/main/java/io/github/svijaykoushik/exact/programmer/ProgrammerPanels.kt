package io.github.svijaykoushik.exact.programmer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.svijaykoushik.exact.R
import io.github.svijaykoushik.exact.calccore.session.CalculatorState
import io.github.svijaykoushik.exact.calccore.session.Radix
import io.github.svijaykoushik.exact.calccore.session.WordSize
import io.github.svijaykoushik.exact.design.CalcDimens
import io.github.svijaykoushik.exact.design.CalcKey
import io.github.svijaykoushik.exact.design.KeyRole
import io.github.svijaykoushik.exact.design.LocalKeyHeight
import io.github.svijaykoushik.exact.design.keyColors
import io.github.svijaykoushik.exact.shell.CalculatorViewModel
import io.github.svijaykoushik.designsystem.theme.EvenTheme
import io.github.svijaykoushik.exact.haptics.pulsing

/** The four renderings of the value, one per radix; touching one selects that radix and the selected one is marked. */
@Composable
internal fun RadixSelector(state: CalculatorState, vm: CalculatorViewModel, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.radix_selector)
    val r = state.radixRenderings
    Column(modifier = modifier.fillMaxWidth().semantics { contentDescription = label }) {
        RadixRow(Radix.Hexadecimal, stringResource(R.string.radix_hexadecimal), stringResource(R.string.radix_hexadecimal_description, r.hexadecimal), r.hexadecimal, state, vm)
        RadixRow(Radix.Decimal, stringResource(R.string.radix_decimal), stringResource(R.string.radix_decimal_description, r.decimal), r.decimal, state, vm)
        RadixRow(Radix.Octal, stringResource(R.string.radix_octal), stringResource(R.string.radix_octal_description, r.octal), r.octal, state, vm)
        RadixRow(Radix.Binary, stringResource(R.string.radix_binary), stringResource(R.string.radix_binary_description, r.binary), r.binary, state, vm)
    }
}

@Composable
private fun RadixRow(radix: Radix, name: String, description: String, text: String, state: CalculatorState, vm: CalculatorViewModel) {
    val selected = state.radix == radix
    val colors = keyColors(KeyRole.Toggle, MaterialTheme.colorScheme, EvenTheme.colors, selected)
    Surface(
        color = colors.container,
        contentColor = colors.content,
        shape = RoundedCornerShape(CalcDimens.KeyCorner),
        border = colors.border?.let { BorderStroke(if (selected) 2.dp else 1.dp, it) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = pulsing { vm.setRadix(radix) })
            .semantics { contentDescription = description }
            .testTag("radix-${radix.name.lowercase()}"),
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(name, style = MaterialTheme.typography.titleSmall, color = colors.content)
            Text(text, style = MaterialTheme.typography.bodyLarge, color = colors.content, maxLines = 1, modifier = Modifier.weight(1f))
        }
    }
}

/** QWORD, DWORD, WORD and BYTE as one choice. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WordSizeSelector(state: CalculatorState, vm: CalculatorViewModel, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.word_size_selector)
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth().semantics { contentDescription = label }) {
        val sizes = WordSize.values()
        sizes.forEachIndexed { index, size ->
            val description = stringResource(
                when (size) {
                    WordSize.QWord -> R.string.word_qword_description
                    WordSize.DWord -> R.string.word_dword_description
                    WordSize.Word -> R.string.word_word_description
                    WordSize.Byte -> R.string.word_byte_description
                },
            )
            SegmentedButton(
                selected = state.wordSize == size,
                onClick = pulsing { vm.setWordSize(size) },
                shape = SegmentedButtonDefaults.itemShape(index, sizes.size),
                modifier = Modifier.semantics { contentDescription = description }.testTag("word-${size.name.lowercase()}"),
            ) {
                Text(
                    stringResource(
                        when (size) {
                            WordSize.QWord -> R.string.word_qword
                            WordSize.DWord -> R.string.word_dword
                            WordSize.Word -> R.string.word_word
                            WordSize.Byte -> R.string.word_byte
                        },
                    ),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize),
                )
            }
        }
    }
}

/**
 * One toggle per bit of the word, most significant first, eight to a row (two groups of four with a gap between them).
 * A set bit is shown selected; touching a toggle flips that bit.
 */
@Composable
internal fun BitPanel(state: CalculatorState, vm: CalculatorViewModel, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.bit_panel)
    val bits = state.bits
    val set = stringResource(R.string.bit_set)
    val clear = stringResource(R.string.bit_clear)
    // Material gives every clickable surface a 48 dp touch target in the layout; eight of those do not fit a phone,
    // so the bit toggles are 40 dp wide as the spec says (and 48 dp tall)
    CompositionLocalProvider(LocalKeyHeight provides CalcDimens.BitHeight, LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Column(modifier = modifier.fillMaxWidth().semantics { contentDescription = label }, verticalArrangement = Arrangement.spacedBy(CalcDimens.KeyGap / 2)) {
            for (top in bits.size - 1 downTo 0 step 8) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (index in top downTo top - 7) {
                        val on = bits[index]
                        CalcKey(
                            description = stringResource(R.string.bit_description, index, if (on) set else clear),
                            role = KeyRole.Toggle,
                            onClick = { vm.toggleBit(index) },
                            label = if (on) set else clear,
                            selected = on,
                            testTag = "bit-$index",
                            minWidth = CalcDimens.BitWidth,
                            modifier = Modifier.padding(end = if (index % 4 == 0 && index != top - 7) CalcDimens.BitGroupGap else 0.dp),
                        )
                    }
                }
            }
        }
    }
}
