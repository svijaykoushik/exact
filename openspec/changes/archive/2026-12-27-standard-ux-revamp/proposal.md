# Proposal

## Why

In Standard mode, the current 6x4 keypad plus separate `MemoryBar` pushes the primary numeric and operator keys lower and forces `CE` and `C` to occupy two separate top-row slots. Revamping Standard mode to a 5x4 keypad with a smart `CE/C` toggle and a horizontally scrollable chip-like action bar improves thumb reachability and reduces vertical clutter while preserving the Even Design System's Sage Green operator palette.

## What Changes

- **Standard mode 5x4 keypad**:
  - Replace the 6x4 grid in `StandardKeypad` with a 5x4 grid.
  - Position `CE/C`, `Backspace`, `%`, and `÷` on the fifth row from the bottom (top row of the 5x4 grid), in that order.
  - Keep the right-column operator order top-to-bottom as `÷`, `×`, `−`, `+`, `=`.
  - Keep all main operator buttons (`÷`, `×`, `−`, `+`) on the existing `KeyRole.Operator` Sage Green token (`colorScheme.primary` / `onPrimary`, and `primaryContainer` when pending).
- **Smart `CE/C` toggle (Standard mode)**:
  - Combine `CE` (`Key.ClearEntry`) and `C` (`Key.Clear`) into a single key in Standard mode.
  - Show and dispatch `CE` when the engine has an active entry to clear, and `C` when the entry is already cleared, after `=`, or in an error state.
- **Horizontally scrollable action bar (Standard mode)**:
  - Replace the separate `MemoryBar` and the remaining unary operator row (`1/x`, `x²`, `√`) in Standard mode with a single horizontally scrollable row of chip-height buttons (`1/x`, `x²`, `√`, `MC`, `MR`, `M+`, `M-`, `MS`, and `M` on narrow windows) that maintain a >= 48 dp touch target.
- **Unchanged modes**:
  - Scientific, Programmer, and Converter modes keep their existing keypads and `MemoryBar`.

## Capabilities

### New Capabilities
- None.

### Modified Capabilities
- `app-shell`: Standard mode keypad layout (5x4 grid, `÷, ×, −, +, =` column order, smart `CE/C` toggle, and horizontally scrollable action bar for `1/x`, `x²`, `√`, and memory actions).
- `calculator-design-system`: Chip-height action bar items in Standard mode (smaller visual chip height while preserving the >= 48 dp touch target and existing `KeyRole` color tokens).
- `calculator-session`: Expose entry-active state on `CalculatorState` (`canClearEntry`) so the UI's smart `CE/C` toggle reflects the engine's actual input state.

## Impact

- **calc-core**: `CalculatorState` (add `canClearEntry: Boolean = false`) and `CalculatorSession` (populate `canClearEntry` from the engine/input state).
- **app**: `StandardKeypad.kt`, `CalculatorScreen.kt`, `CalcTokens.kt`, `CalcKey.kt` (or a dedicated chip component), `docs/design-system-gaps.md`, and string resources for `CE/C` accessibility/labels.
- **Tests**: Unit tests in `calc-core` and `app/src/test`, and Compose UI tests in `CalculatorFlowTest.kt` for the 5x4 layout, smart `CE/C` toggle, and scrollable action bar.
