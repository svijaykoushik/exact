package io.github.svijaykoushik.exact.scientific

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.svijaykoushik.exact.R
import io.github.svijaykoushik.exact.calccore.session.CalculatorState
import io.github.svijaykoushik.exact.calccore.session.Key
import io.github.svijaykoushik.exact.design.ActionChip
import io.github.svijaykoushik.exact.design.CalcDimens
import io.github.svijaykoushik.exact.design.CalcKey
import io.github.svijaykoushik.exact.design.KeyRole
import io.github.svijaykoushik.exact.design.LocalKeyHeight
import io.github.svijaykoushik.exact.design.info
import io.github.svijaykoushik.exact.shell.CalculatorViewModel
import io.github.svijaykoushik.exact.shell.KeyRow
import io.github.svijaykoushik.exact.shell.SessionKey
import io.github.svijaykoushik.exact.shell.pendingOperator
import io.github.svijaykoushik.designsystem.theme.EvenTheme

/** The flyout rows are drawn 12 dp apart, so each key takes 6 dp of that above and below. */
private val FlyoutInset = CalcDimens.KeyGap * 3 / 4

/** The trigonometric key of position [i] (0 sine, 1 cosine, 2 tangent) for the toggles, as Microsoft's scientific keypad has them. */
internal fun trigKey(i: Int, second: Boolean, hyp: Boolean, rec: Boolean): Key {
    val table = arrayOf(
        // sin, cos, tan by (second, hyp, rec)
        arrayOf(arrayOf(arrayOf(Key.Sin, Key.Cos, Key.Tan), arrayOf(Key.Sec, Key.Csc, Key.Cot)), arrayOf(arrayOf(Key.Sinh, Key.Cosh, Key.Tanh), arrayOf(Key.Sech, Key.Csch, Key.Coth))),
        arrayOf(arrayOf(arrayOf(Key.ArcSin, Key.ArcCos, Key.ArcTan), arrayOf(Key.ArcSec, Key.ArcCsc, Key.ArcCot)), arrayOf(arrayOf(Key.ArcSinh, Key.ArcCosh, Key.ArcTanh), arrayOf(Key.ArcSech, Key.ArcCsch, Key.ArcCoth))),
    )
    return table[if (second) 1 else 0][if (hyp) 1 else 0][if (rec) 1 else 0][i]
}

/**
 * Upstream Windows Calculator Scientific keypad: `Trigonometry` and `Function` flyout triggers above a 5x7 grid
 * (`2nd`, `pi`, `e`, smart `CE`/`C`, backspace on row 1; `mod` and algebra/powers on the left and top; digits and
 * operators on rows 3-7). Used identically on both narrow and wide windows.
 */
@Composable
internal fun ScientificKeypad(state: CalculatorState, vm: CalculatorViewModel) {
    var second by rememberSaveable { mutableStateOf(false) }
    var trigSecond by rememberSaveable { mutableStateOf(false) }
    var hyp by rememberSaveable { mutableStateOf(false) }
    var trigOpen by remember { mutableStateOf(false) }
    var funcOpen by remember { mutableStateOf(false) }
    val pending = pendingOperator(state.expressionText)
    val clearKey = if (state.canClearEntry) Key.ClearEntry else Key.Clear

    @Composable fun RowScope.key(k: Key) = SessionKey(k, vm, selected = k == pending)
    @Composable fun RowScope.toggle(label: String, description: String, on: Boolean, tag: String, onClick: () -> Unit) =
        CalcKey(description, KeyRole.Toggle, onClick, Modifier.weight(1f), label = label, selected = on, testTag = tag)

    @Composable fun RowScope.flyoutKey(k: Key, onPick: () -> Unit) {
        val info = k.info()
        CalcKey(
            description = stringResource(info.description),
            role = info.role,
            onClick = { vm.press(k); onPick() },
            modifier = Modifier.weight(1f),
            label = info.label,
            testTag = "key-${k.name}",
        )
    }

    CompositionLocalProvider(LocalKeyHeight provides CalcDimens.KeyMinSize) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = CalcDimens.KeyGap / 2),
                horizontalArrangement = Arrangement.spacedBy(CalcDimens.KeyGap),
            ) {
                Box {
                    ActionChip(
                        description = stringResource(R.string.trig_flyout_description),
                        role = KeyRole.Function,
                        onClick = { trigOpen = true },
                        label = "${stringResource(R.string.trig_flyout)} ▾",
                        selected = trigOpen,
                        testTag = "flyout-trig",
                    )
                    DropdownMenu(
                        expanded = trigOpen,
                        onDismissRequest = { trigOpen = false },
                        containerColor = EvenTheme.colors.card,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = CalcDimens.KeyGap, vertical = CalcDimens.KeyGap / 4).width(228.dp),
                        ) {
                            KeyRow(FlyoutInset) {
                                toggle(stringResource(R.string.second), stringResource(R.string.second_description), trigSecond, "trig-second") { trigSecond = !trigSecond }
                                toggle(stringResource(R.string.hyp), stringResource(R.string.hyp_description), hyp, "toggle-hyp") { hyp = !hyp }
                            }
                            KeyRow(FlyoutInset) {
                                flyoutKey(trigKey(0, trigSecond, hyp, false)) { trigOpen = false }
                                flyoutKey(trigKey(1, trigSecond, hyp, false)) { trigOpen = false }
                                flyoutKey(trigKey(2, trigSecond, hyp, false)) { trigOpen = false }
                            }
                            KeyRow(FlyoutInset) {
                                flyoutKey(trigKey(0, trigSecond, hyp, true)) { trigOpen = false }
                                flyoutKey(trigKey(1, trigSecond, hyp, true)) { trigOpen = false }
                                flyoutKey(trigKey(2, trigSecond, hyp, true)) { trigOpen = false }
                            }
                        }
                    }
                }
                Box {
                    ActionChip(
                        description = stringResource(R.string.function_flyout_description),
                        role = KeyRole.Function,
                        onClick = { funcOpen = true },
                        label = "${stringResource(R.string.function_flyout)} ▾",
                        selected = funcOpen,
                        testTag = "flyout-function",
                    )
                    DropdownMenu(
                        expanded = funcOpen,
                        onDismissRequest = { funcOpen = false },
                        containerColor = EvenTheme.colors.card,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = CalcDimens.KeyGap, vertical = CalcDimens.KeyGap / 4).width(160.dp),
                        ) {
                            KeyRow(FlyoutInset) {
                                flyoutKey(Key.Floor) { funcOpen = false }
                                flyoutKey(Key.Ceil) { funcOpen = false }
                            }
                            KeyRow(FlyoutInset) {
                                flyoutKey(Key.Random) { funcOpen = false }
                                flyoutKey(Key.Dms) { funcOpen = false }
                            }
                        }
                    }
                }
            }

            KeyRow {
                toggle(stringResource(R.string.second), stringResource(R.string.second_description), second, "toggle-second") { second = !second }
                key(Key.Pi); key(Key.Euler); key(clearKey); key(Key.Backspace)
            }
            KeyRow {
                key(if (second) Key.Cube else Key.Square)
                key(Key.Reciprocal); key(Key.Abs); key(Key.Exp); key(Key.Mod)
            }
            KeyRow {
                key(if (second) Key.CubeRoot else Key.SquareRoot)
                key(Key.OpenParenthesis); key(Key.CloseParenthesis); key(Key.Factorial); key(Key.Divide)
            }
            KeyRow {
                key(if (second) Key.YRoot else Key.Power)
                key(Key.Seven); key(Key.Eight); key(Key.Nine); key(Key.Multiply)
            }
            KeyRow {
                key(if (second) Key.TwoPowerX else Key.TenPowerX)
                key(Key.Four); key(Key.Five); key(Key.Six); key(Key.Subtract)
            }
            KeyRow {
                key(if (second) Key.LogBaseY else Key.Log)
                key(Key.One); key(Key.Two); key(Key.Three); key(Key.Add)
            }
            KeyRow {
                key(if (second) Key.EPowerX else Key.Ln)
                key(Key.Negate); key(Key.Zero); key(Key.Decimal); key(Key.Equals)
            }
        }
    }
}
