package io.github.svijaykoushik.exact.standard

import androidx.compose.runtime.Composable
import io.github.svijaykoushik.exact.calccore.session.CalculatorState
import io.github.svijaykoushik.exact.shell.CalculatorViewModel
import io.github.svijaykoushik.exact.shell.CoreKeypadGrid

/** The standard keypad: four columns by five rows, with smart CE/C and operators ÷, ×, −, +, = on the right. */
@Composable
internal fun StandardKeypad(state: CalculatorState, vm: CalculatorViewModel) {
    CoreKeypadGrid(state, vm)
}
