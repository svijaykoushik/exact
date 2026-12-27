package com.even.calculator.standard

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.even.calculator.calccore.session.CalculatorState
import com.even.calculator.calccore.session.Key
import com.even.calculator.shell.CalculatorViewModel
import com.even.calculator.shell.KeyRow
import com.even.calculator.shell.SessionKey
import com.even.calculator.shell.pendingOperator

/** The standard keypad: four columns by five rows, with smart CE/C and operators ÷, ×, −, +, = on the right. */
@Composable
internal fun StandardKeypad(state: CalculatorState, vm: CalculatorViewModel) {
    val pending = pendingOperator(state.expressionText)
    @Composable fun row(vararg keys: Key) = KeyRow { keys.forEach { SessionKey(it, vm, selected = it == pending) } }
    val clearKey = if (state.canClearEntry) Key.ClearEntry else Key.Clear
    Column {
        row(clearKey, Key.Backspace, Key.Percent, Key.Divide)
        row(Key.Seven, Key.Eight, Key.Nine, Key.Multiply)
        row(Key.Four, Key.Five, Key.Six, Key.Subtract)
        row(Key.One, Key.Two, Key.Three, Key.Add)
        row(Key.Negate, Key.Zero, Key.Decimal, Key.Equals)
    }
}
