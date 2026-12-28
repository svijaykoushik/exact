# Proposal

## Why

The current Scientific mode splits functions across a 3-page `HorizontalPager` + `TabRow` on narrow windows and a 5+4 split on wide windows, diverging from the upstream Windows Calculator Scientific layout that users expect. Adopting the upstream 5×7 Scientific keypad with `DEG`/`F-E` controls and `Trigonometry`/`Function` flyouts across both narrow and wide windows brings Scientific mode in line with Microsoft's design while preserving `mod` (instead of `%`) for algebraic consistency.

## What Changes

- Replace the current paged/tabbed `ScientificKeypad` (and wide 5+4 split) with the upstream Windows Calculator Scientific layout on both narrow (`< 600 dp`) and wide (`>= 600 dp`) windows:
  - Angle mode (`DEG`/`RAD`/`GRAD`) and `F-E` toggle row above `MemoryBar` (or alongside it in the Scientific header controls).
  - `MemoryBar` (`MC`, `MR`, `M+`, `M-`, `MS`, and `M` on narrow windows).
  - `Trigonometry` and `Function` flyout triggers:
    - `Trigonometry` opens a popover/dropdown with `2nd`, `hyp`, and the 6 trigonometric functions (`sin`, `cos`, `tan`, `sec`, `csc`, `cot`, updating for `2nd` and `hyp`).
    - `Function` opens a popover/dropdown with `⌊x⌋`, `⌈x⌉`, `rand`, and `dms` (omitting `|x|` since it is already on the main keypad).
  - 5-column × 7-row Scientific keypad grid:
    - Row 1: `2nd`, `π`, `e`, `CE`/`C` (smart toggle), `⌫`
    - Row 2: `x²` (`x³`), `¹⁄ₓ`, `|x|`, `exp`, `mod`
    - Row 3: `²√x` (`³√x`), `(`, `)`, `n!`, `÷`
    - Row 4: `xʸ` (`ʸ√x`), `7`, `8`, `9`, `×`
    - Row 5: `10ˣ` (`2ˣ`), `4`, `5`, `6`, `−`
    - Row 6: `log` (`logᵧx`), `1`, `2`, `3`, `+`
    - Row 7: `ln` (`eˣ`), `±`, `0`, `.`, `=`
  - Update key labels in `tools/app/gen_keytable.py` / `KeyTable.kt` to use Unicode mathematical notation (`¹⁄ₓ`, `²√x`, `³√x`, `xʸ`, `ʸ√x`, `10ˣ`, `2ˣ`, `eˣ`) instead of plain ASCII (`1/x`, `√`, `∛`, `x^y`, `y√x`, `10^x`, `2^x`, `e^x`), and use `2ⁿᵈ` and `ƒunctions` in `strings.xml`.
  - Wide mode (`>= 600 dp`) keeps the same 5×7 Scientific keypad on the left and the docked History/Memory side panel on the right.
- Remove the `Algebra` / `Trig` / `Numbers` pager tabs and the `%` key from Scientific mode (**BREAKING** for Scientific UI layout/test tags; Standard mode's 5×4 `CoreKeypadGrid` with `%` and scrollable action bar remain unchanged).

## Capabilities

### New Capabilities
<!-- None -->

### Modified Capabilities
- `app-shell`: Replace `Scientific function groups`, `Keys within reach of the thumb`, and `Swiping between function groups` with the upstream 5×7 Scientific keypad, `DEG`/`F-E` controls, and `Trigonometry`/`Function` flyouts on both narrow and wide windows.

## Impact

- `app/src/main/java/com/even/calculator/scientific/ScientificKeypad.kt` (rewritten for the OG 5×7 layout and `Trigonometry`/`Function` flyouts)
- `app/src/main/java/com/even/calculator/shell/CalculatorScreen.kt` (Scientific `DEG`/`F-E` row placement if rendered outside `ScientificKeypad`, or kept self-contained in `ScientificKeypad`)
- `tools/app/gen_keytable.py`, `app/src/main/java/com/even/calculator/design/KeyTable.kt`, `app/src/main/res/values/keys.xml` (mathematical notation labels)
- `app/src/androidTest/java/com/even/calculator/CalculatorFlowTest.kt` (update Scientific mode UI tests for flyouts and 5×7 grid instead of `group-pager` / `group-0..2`)
- `calc-core`: No changes required; all commands (`Mod`, `Dms`, `Floor`, `Ceil`, `Random`, `FToE`, `Degrees`/`Radians`/`Grads`, trig/inverse/hyperbolic, `2nd` functions) already exist.
