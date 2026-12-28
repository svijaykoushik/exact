# Tasks

## 1. Unify Keypad Color Tokens

- [x] 1.1 Update `keyColors()` in `app/src/main/java/com/even/calculator/design/CalcTokens.kt` so `KeyRole.Equals` uses `scheme.primary` / `scheme.onPrimary` (matching `KeyRole.Operator`), `KeyRole.Clear` and `KeyRole.Memory` use `even.card` / `even.ink` / `even.outline` (matching `KeyRole.Function` / `%`), and update `DesignTokensTest.kt` to verify all role mappings and >= 4.5:1 contrast in both light and dark themes (`./gradlew :app:testDebugUnitTest --tests com.even.calculator.design.DesignTokensTest`).
- [x] 1.2 Update `docs/design-system-gaps.md` to reflect the unified Sage accent for `Operator` and `Equals`, the `Function`-aligned `Clear` and `Memory` roles, and remove the obsolete light-amber `onSecondary` workaround note.

## 2. Align Scientific 5×4 Core Grid with Standard Mode

- [x] 2.1 Update `ScientificKeypad.kt` (sharing a 5×4 core grid composable with `StandardKeypad.kt` or mirroring its exact row layout) so `numericBlock` uses `CE/C` (smart toggle on `state.canClearEntry`), `⌫`, `%`, `÷` on row 1 and `±`, `0`, `.`, `=` on row 5, anchored to the right edge on wide windows and at the bottom on narrow windows.
- [x] 2.2 Update and run unit/UI tests for `StandardKeypad` and `ScientificKeypad` (`./gradlew :app:testDebugUnitTest`) to verify the unified 5×4 core grid layout, smart `CE/C` toggle, and all existing calculator tests pass.
