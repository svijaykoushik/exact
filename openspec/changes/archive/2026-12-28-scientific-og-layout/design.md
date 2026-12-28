# Design

## Context

See `proposal.md` for motivation and scope. Currently `ScientificKeypad.kt` renders a `fixedRow` (`2nd`, `π`, `e`, `(`, `)`), a 3-page `HorizontalPager` + `TabRow` (`Algebra`, `Trig`, `Numbers`), and `CoreKeypadGrid` (5×4 with `%`) on narrow windows, and a 5+4 split on wide (`>= 600 dp`) windows. `CalculatorScreen.kt` places `MemoryBar` above the keypad column.

All required `Key` entries (`Mod`, `Exp`, `Abs`, `Floor`, `Ceil`, `Random`, `Dms`, `FToE`, `Degrees`/`Radians`/`Grads`, `2nd` power/log/root keys, and all 24 trig/inverse/hyperbolic keys) already exist in `calc-core` and `KeyTable.kt`.

## Goals / Non-Goals

**Goals:**
- Match the upstream Windows Calculator Scientific layout on both narrow (`< 600 dp`) and wide (`>= 600 dp`) windows:
  - `DEG / RAD / GRAD` + `F-E` bar
  - `MemoryBar`
  - `Trigonometry` and `Function` flyout triggers
  - 5×7 keypad grid (with smart `CE`/`C`, `mod`, and no `%`)
- Preserve all Even Design System tokens (`EvenTheme.colors`, `MaterialTheme`), `>= 48 dp` touch targets, and spoken content descriptions.
- Keep Standard mode (`StandardKeypad`, `CoreKeypadGrid`, `StandardActionBar`) and `calc-core` untouched.

**Non-Goals:**
- Adding a separate `→deg` (DMS-to-degrees) command to `calc-core` (upstream's `Function` flyout has `→deg`, which `calc-core` does not expose separately from angle mode `Key.Degrees`; `Function` will expose the 4 non-duplicated keys: `⌊x⌋`, `⌈x⌉`, `rand`, `dms`, while `|x|` remains on row 2 of the main keypad).
- Changing Programmer or Converter layouts.

## Decisions

1. **Row ordering & compact top controls (`DEG`/`F-E`, `MemoryBar`, `Trigonometry`/`Function`):**
   - `CalculatorScreen.kt` renders `MemoryBar` above the keypad area in Scientific mode. Placing `DEG`/`F-E` either at the top of `ScientificKeypad` (right below `MemoryBar`) or above `MemoryBar` in `CalculatorScreen` affects vertical rhythm. Placing `DEG` and `F-E` in `CalculatorScreen` right above `MemoryBar` (or in a `ScientificHeader` composable) matches the exact upstream screenshot order (`DEG / F-E` → `MemoryBar` → `Trigonometry / Function` → `5×7 grid`).
   - To keep the 10-row vertical budget comfortable on ~640–800 dp portrait phones without crowding `CalcDisplay`, `DEG`, `F-E`, `Trigonometry`, and `Function` triggers can use compact visual height (`ActionChipHeight` / `36.dp`–`40.dp` visual surface inside a `48.dp` minimum touch target, matching `ActionChip` in `CalcKey.kt`), while the 5×7 keypad keys use `LocalKeyHeight provides CalcDimens.KeyMinSize` (`48.dp`).

2. **Flyout implementation (`Trigonometry` & `Function`):**
   - Use Material 3 `DropdownMenu` anchored to each trigger button (with `EvenTheme.colors` / `MaterialTheme` surface tokens — no color literals).
   - `Trigonometry` flyout: `2nd` toggle, `hyp` toggle, and a 3×2 grid of `trigKey(0..2, ...)` and `trigKey(0..2, ..., rec = true)` so all 6 functions (`sin, cos, tan, sec, csc, cot` or their `2nd`/`hyp` variants) are visible at once, eliminating the need for the `rec` toggle.
   - `Function` flyout: `⌊x⌋`, `⌈x⌉`, `rand`, `dms` in a 2×2 grid (`|x|` is omitted from the flyout to avoid duplicating the row 2 key). Pressing a function key dispatches `vm.press(key)` and closes the flyout; pressing `2nd` or `hyp` inside `Trigonometry` keeps the flyout open so the user can see the updated labels before picking a trig function.

3. **Wide mode (`>= 600 dp`):**
   - Remove the `wide` branch that split `ScientificKeypad` into 5+4 columns. Both narrow and wide pass into the same 5×7 `ScientificKeypad`; on wide windows `CalculatorScreen` already docks `SidePanel` (320 dp) on the right, giving the 5×7 grid the remaining width.

## Risks / Trade-offs

- **Vertical height on small portrait phones:** 10 rows × 48 dp + gaps ≈ 550 dp. Using `ActionChip`-style 48 dp touch targets with 36 dp visual chips for `DEG`/`F-E` and `Trigonometry`/`Function` keeps the stack compact, and `CalculatorScreen`'s existing `.verticalScroll(rememberScrollState())` ensures smaller viewports remain usable.
- **Test tag & semantics migration:** `CalculatorFlowTest.kt` currently tests `group-0`, `group-1`, `group-pager`, and `wideScientificShowsAllFunctionKeysWithoutMore`. Those tests must be updated to verify the `Trigonometry` / `Function` flyouts and the 5×7 grid.
- **Deviation from Microsoft upstream:** `Function` flyout omits `→deg` (because `calc-core` does not implement a separate DMS-to-degrees command) and omits `|x|` (to avoid duplicating the `|x|` key already on row 2 of the main keypad). Disclosed in `proposal.md` and `design.md`.
