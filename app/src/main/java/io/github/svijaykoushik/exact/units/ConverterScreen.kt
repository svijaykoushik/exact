package io.github.svijaykoushik.exact.units

import io.github.svijaykoushik.exact.shell.scrollWhenOverflowing
import io.github.svijaykoushik.exact.shell.KeyRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.svijaykoushik.exact.R
import io.github.svijaykoushik.exact.calccore.session.Key
import io.github.svijaykoushik.exact.calcunits.ConverterKey
import io.github.svijaykoushik.exact.calcunits.ConverterState
import io.github.svijaykoushik.exact.calcunits.ConverterUnit
import io.github.svijaykoushik.exact.calcunits.UnitCategory
import io.github.svijaykoushik.exact.design.ActionChip
import io.github.svijaykoushik.exact.design.CalcDimens
import io.github.svijaykoushik.exact.design.CalcKey
import io.github.svijaykoushik.exact.design.FitText
import io.github.svijaykoushik.exact.design.KeyRole
import io.github.svijaykoushik.exact.design.info
import io.github.svijaykoushik.designsystem.theme.EvenTheme
import io.github.svijaykoushik.exact.haptics.Pulse
import io.github.svijaykoushik.exact.haptics.pulsing
import io.github.svijaykoushik.exact.design.pulse
import io.github.svijaykoushik.exact.sounds.sound

/**
 * The unit converter: category, the from field with its unit, the to field with its unit, and the keypad. The to field
 * is read-only. No history and no memory.
 */
@Composable
internal fun ConverterScreen(vm: ConverterViewModel, snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsState()
    val settings by vm.settings.collectAsState()
    val limit = stringResource(R.string.converter_max_digits)
    // the engine counts the digits it dropped at the 15-digit limit; one dropped while this screen is shown is announced
    var announced by remember { mutableIntStateOf(state.maxDigitsCount) }
    LaunchedEffect(state.maxDigitsCount) {
        val dropped = state.maxDigitsCount > announced
        announced = state.maxDigitsCount
        if (dropped) snackbar.showSnackbar(limit)
    }
    Column(modifier = modifier.fillMaxWidth().scrollWhenOverflowing().padding(horizontal = CalcDimens.ScreenPadding, vertical = 8.dp)) {
        CategoryPicker(state.category, vm.categories, vm::selectCategory)
        ConverterField(
            text = localizedConverterText(state.fromText, settings),
            unit = state.fromUnit,
            units = state.units,
            onUnit = vm::selectFromUnit,
            descriptionRes = R.string.converter_from_description,
            tag = "converter-from",
            unitTag = "converter-from-unit",
            modifier = Modifier.padding(top = 8.dp),
        )
        ConverterField(
            text = localizedConverterText(state.toText, settings),
            unit = state.toUnit,
            units = state.units,
            onUnit = vm::selectToUnit,
            descriptionRes = R.string.converter_to_description,
            tag = "converter-to",
            unitTag = "converter-to-unit",
            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
        )
        ConverterKeypad(state, vm)
    }
}

@Composable
private fun CategoryPicker(category: UnitCategory, categories: List<UnitCategory>, onCategory: (UnitCategory) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val label = stringResource(R.string.converter_category, category.name)
    Box {
        ActionChip(
            description = label,
            role = KeyRole.Function,
            onClick = { open = true },
            label = "${category.name} ▾",
            selected = open,
            testTag = "converter-category",
        )
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = EvenTheme.colors.card,
        ) {
            categories.forEach { c ->
                DropdownMenuItem(
                    text = { Text(c.name) },
                    onClick = pulsing { open = false; onCategory(c) },
                    modifier = Modifier.testTag("converter-category-${c.id}"),
                )
            }
        }
    }
}

/** One side of the conversion: the value, large and right-aligned, under its unit, which opens the unit list. */
@Composable
private fun ConverterField(
    text: String,
    unit: ConverterUnit,
    units: List<ConverterUnit>,
    onUnit: (ConverterUnit) -> Unit,
    descriptionRes: Int,
    tag: String,
    unitTag: String,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(descriptionRes, text, unit.name)
    Surface(
        shape = RoundedCornerShape(CalcDimens.KeyCorner),
        color = EvenTheme.colors.card,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Box {
                val unitLabel = "${unit.name} (${unit.abbreviation})"
                ActionChip(
                    description = unitLabel,
                    role = KeyRole.Function,
                    onClick = { open = true },
                    label = "$unitLabel ▾",
                    selected = open,
                    testTag = unitTag,
                )
                DropdownMenu(
                    expanded = open,
                    onDismissRequest = { open = false },
                    containerColor = EvenTheme.colors.card,
                ) {
                    units.forEach { u ->
                        DropdownMenuItem(
                            text = { Text("${u.name} (${u.abbreviation})") },
                            onClick = pulsing { open = false; onUnit(u) },
                            modifier = Modifier.testTag("$unitTag-${u.id}"),
                        )
                    }
                }
            }
            // one element for a screen reader: value and unit together, read again when the value changes
            FitText(
                text = text,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                minSize = 20f,
                color = EvenTheme.colors.ink,
                modifier = Modifier
                    .testTag(tag)
                    .semantics(mergeDescendants = true) {
                        contentDescription = description
                        liveRegion = LiveRegionMode.Polite
                    },
            )
        }
    }
}

/** The converter keys in the calculator's key style: digits, the decimal, negate (only where the category allows it), backspace, clear and swap. */
@Composable
private fun ConverterKeypad(state: ConverterState, vm: ConverterViewModel) {
    @Composable
    fun RowScope.keyButton(key: ConverterKey, modifier: Modifier) =
        ConverterKeyButton(key, vm, enabled = key != ConverterKey.Negate || state.category.supportsNegative, modifier = modifier)

    @Composable
    fun row(vararg keys: ConverterKey) = KeyRow { keys.forEach { keyButton(it, Modifier.weight(1f)) } }

    Column {
        row(ConverterKey.Seven, ConverterKey.Eight, ConverterKey.Nine, ConverterKey.Backspace)
        row(ConverterKey.Four, ConverterKey.Five, ConverterKey.Six, ConverterKey.Clear)
        row(ConverterKey.One, ConverterKey.Two, ConverterKey.Three, ConverterKey.Negate)
        // two keys and the swap key, which takes the width of two: with two gaps, not three, their width differs
        // from the keys above, so it is worked out from the width of the row
        BoxWithConstraints {
            val width = (maxWidth - CalcDimens.KeyGap * 2) / 4
            KeyRow {
                keyButton(ConverterKey.Decimal, Modifier.width(width + CalcDimens.KeyGap))
                keyButton(ConverterKey.Zero, Modifier.width(width + CalcDimens.KeyGap))
                SwapKey(vm, Modifier.width(width * 2 + CalcDimens.KeyGap))
            }
        }
    }
}

@Composable
private fun ConverterKeyButton(key: ConverterKey, vm: ConverterViewModel, enabled: Boolean, modifier: Modifier) {
    val info = sessionKey(key).info()
    val decimalSeparator by vm.decimalSeparator.collectAsState()
    val pulse = if (key == ConverterKey.Backspace) Pulse.Tap else info.role.pulse()
    CalcKey(
        description = stringResource(info.description),
        role = info.role,
        onClick = { vm.press(key) },
        modifier = modifier,
        label = if (key == ConverterKey.Decimal) decimalSeparator.toString() else info.label,
        icon = if (key == ConverterKey.Backspace) ({ androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_backspace), contentDescription = null) }) else null,
        enabled = enabled,
        testTag = "converter-key-${key.name}",
        pulse = pulse,
        sound = sessionKey(key).sound(pulse),
    )
}

@Composable
private fun SwapKey(vm: ConverterViewModel, modifier: Modifier) {
    CalcKey(
        description = stringResource(R.string.converter_swap),
        role = KeyRole.Operator,
        onClick = vm::swap,
        modifier = modifier,
        label = "\u21C5",
        testTag = "converter-swap",
    )
}

/** The session key that carries the label, spoken description and role of a converter key (the same symbols and wording). */
internal fun sessionKey(key: ConverterKey): Key = when (key) {
    ConverterKey.Zero -> Key.Zero
    ConverterKey.One -> Key.One
    ConverterKey.Two -> Key.Two
    ConverterKey.Three -> Key.Three
    ConverterKey.Four -> Key.Four
    ConverterKey.Five -> Key.Five
    ConverterKey.Six -> Key.Six
    ConverterKey.Seven -> Key.Seven
    ConverterKey.Eight -> Key.Eight
    ConverterKey.Nine -> Key.Nine
    ConverterKey.Decimal -> Key.Decimal
    ConverterKey.Negate -> Key.Negate
    ConverterKey.Backspace -> Key.Backspace
    ConverterKey.Clear -> Key.Clear
}
