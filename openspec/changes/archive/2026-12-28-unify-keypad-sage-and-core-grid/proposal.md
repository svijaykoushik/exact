# Proposal

## Why

The calculator keypad currently uses three competing chromatic accents—Sage Green (`primary`) for operators, Amber (`secondary` / `amberSoft`) for equals and memory, and soft Terracotta (`terracottaSoft`) for clear/backspace—creating visual noise and low background contrast for the soft-tinted keys. Unifying all primary action keys (`Operator`, `Clear`, `Equals`) onto a single Sage Green accent (`colorScheme.primary`) and aligning Scientific mode's 5×4 core grid with Standard mode reduces visual clutter, ensures strong contrast against `PaperSurface`/`CharcoalSurface` in both themes, and keeps muscle memory consistent across modes.

## What Changes

- Unify `KeyRole.Operator` and `KeyRole.Equals` onto `MaterialTheme.colorScheme.primary` / `onPrimary` (Sage Green), removing Amber (`secondary`) and Terracotta (`terracottaSoft`) from the keypad; pending operators continue to use `primaryContainer` / `onPrimaryContainer` with a `primary` border.
- **BREAKING (visual/token spec)**: Remove the requirement that the `Equals` key use a different accent from `Operator` keys.
- Neutralize `KeyRole.Clear` (`C`, `CE`, `⌫`) and `KeyRole.Memory` (`MC`, `MR`, `M+`, `M-`, `MS`, `M`) so they use the same surface/border/ink tokens as `KeyRole.Function` (`even.card`, `even.ink`, `even.outline`, matching `%`) instead of `even.terracottaSoft` / `even.amberSoft`.
- Align `ScientificKeypad`'s 5×4 numeric block (anchored to the right on wide windows, at the bottom on narrow windows) with `StandardKeypad`'s exact 5×4 core layout (`CE/C`, `⌫`, `%`, `÷` on row 1; `7–9, ×`; `4–6, −`; `1–3, +`; `±`, `0`, `.`, `=` on row 5), replacing the separate `Clear`/`ClearEntry` bottom-row layout.

## Capabilities

### New Capabilities
- *(none)*

### Modified Capabilities
- `calculator-design-system`: Update `Key roles` so `Operator` and `Equals` share `colorScheme.primary` / `onPrimary` (Sage Green), and `Clear` and `Memory` share `Function` tokens (`card`, `ink`, `outline`).
- `app-shell`: Update `Keys within reach of the thumb` so Scientific mode's 5×4 numeric block uses the same 5×4 core layout as Standard mode (anchored to the right edge on wide windows).

## Impact

- `app/src/main/java/com/even/calculator/design/CalcTokens.kt`: Update `keyColors()` mapping for `Equals`, `Clear`, and `Memory` (and remove `betterContent()` workaround if no longer needed).
- `app/src/main/java/com/even/calculator/scientific/ScientificKeypad.kt`: Update `numericBlock` to match `StandardKeypad`'s 5×4 layout (`CE/C`, `⌫`, `%`, `÷` ... `±`, `0`, `.`, `=`).
- `app/src/test/java/com/even/calculator/design/DesignTokensTest.kt`: Update role assertions (`equalsIsNotTheOperatorColor`, `designSystemOnSecondaryOnLightAmberFailsAndTheKeyDoesNotUseIt`) and add assertions for unified Sage `Clear`/`Equals` and `Memory` == `Function`.
- `app/src/androidTest/...` / UI tests referencing Scientific mode's bottom row (`ClearEntry`, `Clear`, `Backspace`, `Equals` positions) if any.
- `docs/design-system-gaps.md`: Update role mapping table and remove the obsolete `onSecondary` light-amber workaround entry.
