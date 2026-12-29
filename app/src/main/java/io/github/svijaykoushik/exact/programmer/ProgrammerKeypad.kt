package io.github.svijaykoushik.exact.programmer

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.svijaykoushik.exact.calccore.session.CalculatorState
import io.github.svijaykoushik.exact.calccore.session.Key
import io.github.svijaykoushik.exact.design.CalcDimens
import io.github.svijaykoushik.exact.design.LocalKeyHeight
import io.github.svijaykoushik.exact.shell.CalculatorViewModel
import io.github.svijaykoushik.exact.shell.KeyRow
import io.github.svijaykoushik.exact.shell.SessionKey

/**
 * The programmer keypad: the bitwise, shift and rotate operations in four columns, then the digits with A to F in
 * five. A digit the radix does not allow is shown disabled ([CalculatorState.enabledDigits]).
 */
@Composable
internal fun ProgrammerKeypad(state: CalculatorState, vm: CalculatorViewModel) {
    @Composable fun row(vararg keys: Key) = KeyRow { keys.forEach { SessionKey(it, vm, enabled = it !in DIGIT_KEYS || it in state.enabledDigits) } }
    CompositionLocalProvider(LocalKeyHeight provides CalcDimens.KeyMinSize) {
        Column {
            row(Key.And, Key.Or, Key.Xor, Key.Not)
            row(Key.Nand, Key.Nor, Key.LeftShift, Key.RightShift)
            row(Key.RotateLeft, Key.RotateRight, Key.RotateLeftCarry, Key.RotateRightCarry)
            row(Key.LogicalRightShift, Key.OpenParenthesis, Key.CloseParenthesis, Key.Mod)
            row(Key.HexA, Key.ClearEntry, Key.Clear, Key.Backspace, Key.Divide)
            row(Key.HexB, Key.Seven, Key.Eight, Key.Nine, Key.Multiply)
            row(Key.HexC, Key.Four, Key.Five, Key.Six, Key.Subtract)
            row(Key.HexD, Key.One, Key.Two, Key.Three, Key.Add)
            row(Key.HexE, Key.Negate, Key.Zero, Key.HexF, Key.Equals)
        }
    }
}

private val DIGIT_KEYS: Set<Key> = Key.decimalDigits + setOf(Key.HexA, Key.HexB, Key.HexC, Key.HexD, Key.HexE, Key.HexF)
