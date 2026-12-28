package com.even.calculator.standard

import androidx.compose.runtime.Composable
import com.even.calculator.calccore.session.CalculatorState
import com.even.calculator.shell.CalculatorViewModel
import com.even.calculator.shell.CoreKeypadGrid

/** The standard keypad: four columns by five rows, with smart CE/C and operators ÷, ×, −, +, = on the right. */
@Composable
internal fun StandardKeypad(state: CalculatorState, vm: CalculatorViewModel) {
    CoreKeypadGrid(state, vm)
}
