package com.even.calculator.standard

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.even.calculator.calccore.session.CalculatorState
import com.even.calculator.calccore.session.Key
import com.even.calculator.shell.CalculatorViewModel
import com.even.calculator.shell.KeyRow
import com.even.calculator.shell.SessionKey
import com.even.calculator.shell.pendingOperator

/** The standard keypad: four columns by six rows, the operators in the primary color. */
@Composable
internal fun StandardKeypad(state: CalculatorState, vm: CalculatorViewModel) {
    val pending = pendingOperator(state.expressionText)
    @Composable fun row(vararg keys: Key) = KeyRow { keys.forEach { SessionKey(it, vm, selected = it == pending) } }
    Column {
        row(Key.Percent, Key.ClearEntry, Key.Clear, Key.Backspace)
        row(Key.Reciprocal, Key.Square, Key.SquareRoot, Key.Divide)
        row(Key.Seven, Key.Eight, Key.Nine, Key.Multiply)
        row(Key.Four, Key.Five, Key.Six, Key.Subtract)
        row(Key.One, Key.Two, Key.Three, Key.Add)
        row(Key.Negate, Key.Zero, Key.Decimal, Key.Equals)
    }
}
