# Spec Delta: app-shell

## ADDED Requirements

### Requirement: Scientific OG keypad layout
On both narrow and wide (`>= 600 dp`) windows, Scientific mode SHALL present the upstream 5-column by 7-row keypad grid with `mod` (and without `%`), smart `CE`/`C`, Unicode mathematical notation labels (`2ⁿᵈ`, `¹⁄ₓ`, `²√x`/`³√x`, `xʸ`/`ʸ√x`, `10ˣ`/`2ˣ`, `eˣ`), and `2ⁿᵈ` alternate functions in the left column and root/power positions. Wide windows SHALL dock the History/Memory panel beside the 5×7 keypad.

#### Scenario: Scientific 5x7 grid rows
- **WHEN** Scientific mode is shown on a narrow or wide window
- **THEN** the keypad displays the 5×7 grid with `2ⁿᵈ, π, e, CE/C, ⌫` on row 1, `x², ¹⁄ₓ, |x|, exp, mod` on row 2, `²√x, (, ), n!, ÷` on row 3, digits `7–9`, `4–6`, `1–3` with `×`, `−`, `+` on rows 4–6, and `ln, ±, 0, ., =` on row 7

#### Scenario: Second function toggle updates grid keys
- **WHEN** the user toggles `2ⁿᵈ` in Scientific mode
- **THEN** the left-column and root/power keys switch to `x³`, `³√x`, `ʸ√x`, `2ˣ`, `logᵧx`, and `eˣ`

### Requirement: Scientific angle, F-E, and flyout controls
Above the 5×7 Scientific keypad, the screen SHALL display the angle-mode cycle button (`DEG` / `RAD` / `GRAD`) and `F-E` toggle, the `MemoryBar`, and two flyout triggers (`Trigonometry` and `ƒunctions`). Opening `Trigonometry` SHALL present `2ⁿᵈ`, `hyp`, and the 6 trigonometric functions (`sin`, `cos`, `tan`, `sec`, `csc`, `cot`, updated for `2ⁿᵈ` and `hyp`). Opening `ƒunctions` SHALL present `⌊x⌋`, `⌈x⌉`, `rand`, and `dms`.

#### Scenario: Trigonometry flyout dispatches trig functions
- **WHEN** the user opens the `Trigonometry` flyout, toggles `hyp`, and presses `sin`
- **THEN** `Key.Sinh` is dispatched to the session

#### Scenario: Function flyout dispatches number functions
- **WHEN** the user opens the `Function` flyout and presses `⌊x⌋`
- **THEN** `Key.Floor` is dispatched to the session

## MODIFIED Requirements

### Requirement: Standard scrollable action bar
In Standard mode, the unary operators `¹⁄ₓ`, `x²`, `²√x` and the memory operations (`MC`, `MR`, `M+`, `M-`, `MS`, and `M` on narrow windows) SHALL be placed in a single horizontally scrollable action bar above the 5x4 keypad instead of a separate `MemoryBar` and 6th keypad row. Programmer mode SHALL keep its existing `MemoryBar` and keypad unchanged, and Scientific mode SHALL keep its `MemoryBar` above the OG Scientific controls.

#### Scenario: Standard action bar items
- **WHEN** Standard mode is shown on a narrow window
- **THEN** `¹⁄ₓ`, `x²`, `²√x`, `MC`, `MR`, `M+`, `M-`, `MS`, and `M` are reachable in the horizontally scrollable action bar above the 5x4 grid

#### Scenario: Scientific and Programmer modes unchanged
- **WHEN** Scientific or Programmer mode is shown
- **THEN** the standard `MemoryBar` is displayed above the mode's controls

## REMOVED Requirements

### Requirement: Scientific function groups
**Reason**: Replaced by the upstream Windows Calculator Scientific 5×7 keypad and `Trigonometry` / `Function` flyout menus on both narrow and wide windows.
**Migration**: Use `Trigonometry` and `Function` flyouts for trig, hyperbolic, floor, ceil, rand, and dms keys; algebra, exponent, and `mod` keys live directly in the 5×7 grid.

### Requirement: Keys within reach of the thumb
**Reason**: Replaced by the upstream 5×7 Scientific keypad layout (`mod` instead of `%`, `CE/C` and `⌫` on row 1, `÷` on row 3). Standard mode continues to use the 5×4 `CoreKeypadGrid` with `%`.
**Migration**: Scientific mode uses the 5×7 grid defined in `Scientific OG keypad layout`.

### Requirement: Swiping between function groups
**Reason**: The `HorizontalPager` and `Algebra` / `Trig` / `Numbers` tabs are removed in favor of the upstream 5×7 grid and `Trigonometry` / `Function` flyouts.
**Migration**: All Scientific keys are reachable without horizontal paging.
