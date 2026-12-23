package com.even.calculator.scientific

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.even.calculator.R
import com.even.calculator.calccore.session.AngleMode
import com.even.calculator.calccore.session.CalculatorState
import com.even.calculator.calccore.session.Key
import com.even.calculator.design.CalcDimens
import com.even.calculator.design.CalcKey
import com.even.calculator.design.KeyRole
import com.even.calculator.shell.CalculatorViewModel
import com.even.calculator.shell.KeyRow
import com.even.calculator.shell.SessionKey
import com.even.calculator.shell.pendingOperator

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
 * The scientific keypad. A fixed row (2nd, pi, e and the parentheses), then the functions in three groups of two rows
 * (Algebra, Trig, Numbers) and a numeric block whose bottom row holds backspace, clear, clear entry and equals. On narrow
 * windows the groups are pages of a pager above a row of symbol tabs: touching a tab slides
 * its group in, swiping does the same, and the first and last page stretch elastically at the ends. On wide windows
 * all groups are shown at once. The second-function, hyperbolic and reciprocal toggles pick the key a position sends.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun ScientificKeypad(state: CalculatorState, vm: CalculatorViewModel, wide: Boolean) {
    var second by rememberSaveable { mutableStateOf(false) }
    var hyp by rememberSaveable { mutableStateOf(false) }
    var rec by rememberSaveable { mutableStateOf(false) }
    val pending = pendingOperator(state.expressionText)
    @Composable fun RowScope.key(k: Key) = SessionKey(k, vm, selected = k == pending)
    @Composable fun RowScope.toggle(label: String, description: String, on: Boolean, tag: String, onClick: () -> Unit) =
        CalcKey(description, KeyRole.Toggle, onClick, Modifier.weight(1f), label = label, selected = on, testTag = tag)

    // 2nd, the constants and the parentheses stay in view whatever group is shown
    val fixedRow: @Composable () -> Unit = {
        KeyRow {
            toggle(stringResource(R.string.second), stringResource(R.string.second_description), second, "toggle-second") { second = !second }
            key(Key.Pi); key(Key.Euler); key(Key.OpenParenthesis); key(Key.CloseParenthesis)
        }
    }

    // each group is two rows; fewer keys in a row make them wider. The title is a symbol, its description a string
    val groups: List<Triple<String, String, @Composable () -> Unit>> = listOf(
        Triple(stringResource(R.string.tab_algebra), stringResource(R.string.tab_algebra_description)) {
            KeyRow { key(if (second) Key.Cube else Key.Square); key(Key.Reciprocal); key(Key.Mod); key(Key.Factorial); key(Key.Abs) }
            KeyRow {
                key(if (second) Key.CubeRoot else Key.SquareRoot); key(if (second) Key.YRoot else Key.Power)
                key(if (second) Key.TwoPowerX else Key.TenPowerX); key(if (second) Key.LogBaseY else Key.Log); key(if (second) Key.EPowerX else Key.Ln)
            }
        },
        Triple(stringResource(R.string.tab_trig), stringResource(R.string.tab_trig_description)) {
            KeyRow {
                key(trigKey(0, second, hyp, rec)); key(trigKey(1, second, hyp, rec)); key(trigKey(2, second, hyp, rec))
                toggle(stringResource(R.string.hyp), stringResource(R.string.hyp_description), hyp, "toggle-hyp") { hyp = !hyp }
                toggle(stringResource(R.string.rec), stringResource(R.string.rec_description), rec, "toggle-rec") { rec = !rec }
            }
            KeyRow {
                val angle = when (state.angleMode) { AngleMode.Degrees -> "DEG"; AngleMode.Radians -> "RAD"; AngleMode.Grads -> "GRAD" }
                val next = when (state.angleMode) { AngleMode.Degrees -> Key.Radians; AngleMode.Radians -> Key.Grads; AngleMode.Grads -> Key.Degrees }
                CalcKey(stringResource(R.string.angle_description, angle), KeyRole.Toggle, { vm.press(next) }, Modifier.weight(1f), label = angle, testTag = "angle")
                SessionKey(Key.FToE, vm, selected = state.isExponentialFormat, roleOverride = KeyRole.Toggle)
            }
        },
        Triple(stringResource(R.string.tab_numbers), stringResource(R.string.tab_numbers_description)) {
            KeyRow { key(Key.Exp); key(Key.Floor); key(Key.Ceil) }
            KeyRow { key(Key.Dms); key(Key.Random) }
        },
    )

    // the digits with the keys that are needed while typing at the bottom, in reach of the thumb; = is as big as +
    val numericBlock: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier) {
            KeyRow { key(Key.Seven); key(Key.Eight); key(Key.Nine); key(Key.Divide) }
            KeyRow { key(Key.Four); key(Key.Five); key(Key.Six); key(Key.Multiply) }
            KeyRow { key(Key.One); key(Key.Two); key(Key.Three); key(Key.Subtract) }
            KeyRow { key(Key.Negate); key(Key.Zero); key(Key.Decimal); key(Key.Add) }
            KeyRow { key(Key.Backspace); key(Key.Clear); key(Key.ClearEntry); key(Key.Equals) }
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(com.even.calculator.design.LocalKeyHeight provides CalcDimens.KeyMinSize) {
        if (wide) {
            Row(horizontalArrangement = Arrangement.spacedBy(CalcDimens.ScreenPadding)) {
                Column(Modifier.weight(5f)) { fixedRow(); groups.forEach { (_, _, content) -> content() } }
                numericBlock(Modifier.weight(4f))
            }
        } else {
            val pager = rememberPagerState { groups.size }
            val scope = rememberCoroutineScope()
            Column {
                fixedRow()
                // every group stays composed so its keys are always in the semantics tree; the default overscroll effect
                // stretches the first and last group at the ends
                HorizontalPager(state = pager, modifier = Modifier.testTag("group-pager"), beyondViewportPageCount = groups.size, pageSpacing = CalcDimens.ScreenPadding, verticalAlignment = Alignment.Top) { page ->
                    Column { groups[page].third() }
                }
                // the tabs sit under the keys they switch, near the thumb
                TabRow(
                    selectedTabIndex = pager.currentPage,
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    divider = {},
                ) {
                    groups.forEachIndexed { index, (title, description, _) ->
                        Tab(
                            selected = pager.currentPage == index,
                            onClick = { scope.launch { pager.animateScrollToPage(index) } },
                            text = { Text(title, style = MaterialTheme.typography.titleLarge) },
                            modifier = Modifier.heightIn(min = CalcDimens.KeyMinSize).testTag("group-$index").semantics { contentDescription = description },
                        )
                    }
                }
                numericBlock(Modifier)
            }
        }
    }
}
