# Design

## Context

See [proposal.md](proposal.md) for motivation and scope. Currently, `CalculatorScreen` renders `MemoryBar` above all calculator keypads, and `StandardKeypad` renders a 6x4 grid with separate `ClearEntry` (`CE`) and `Clear` (`C`) keys on the top row and `1/x`, `x²`, `√`, `÷` on the second row. `CalculatorState` in `calc-core` does not currently expose whether the engine is mid-entry.

## Goals / Non-Goals

**Goals:**
- Reorganize Standard mode into a 5x4 grid (`CE/C, Backspace, %, ÷` on row 5 from bottom; `÷, ×, −, +, =` down the right column) for thumb reachability.
- Keep `KeyRole.Operator` (`colorScheme.primary` Sage Green) unchanged for all main operators.
- Provide an engine-backed `canClearEntry` flag on `CalculatorState` so Standard mode's `CE/C` toggle reflects Microsoft's input state machine rather than UI string heuristics.
- Collapse `1/x`, `x²`, `√` and memory controls into a horizontally scrollable chip-height action bar in Standard mode while preserving >= 48 dp touch targets.

**Non-Goals:**
- Changing Scientific, Programmer, or Converter layouts or `MemoryBar` behavior.
- Altering Microsoft's underlying `CommandCLEAR` / `CommandCENTR` state machine semantics.
- Introducing custom color literals outside `EvenTheme.colors` and `MaterialTheme.colorScheme`.

## Decisions

### 1. Engine-backed `canClearEntry` in `calc-core`
- **Decision**: Expose `val canClearEntry: Boolean = false` on `CalculatorState`, populated by `CalculatorSession.snapshot()` from `CalculatorEngine` / `CalculationManager`'s input state (`!sink.isError && engine.isInInput` or equivalent non-zero/active-input check verified against `CalculatorEngine`).
- **Rationale**: String heuristics in the UI (such as `primaryText != "0"`) break on locale digits (`٠`), `"0."`, or post-`=` results where `CE` vs `C` behavior is governed by the engine state machine.
- **Alternative considered**: UI-only check against `primaryText` and `expressionText`. Rejected as fragile across locales and post-equals states.

### 2. Standard-only action bar vs. shared `MemoryBar`
- **Decision**: In `CalculatorScreen.kt`, render the new horizontally scrollable `StandardActionBar` only when `state.mode == SessionMode.Standard`, and keep `MemoryBar` for `Scientific` and `Programmer`.
- **Rationale**: Explicitly scoped to Standard mode only; Scientific and Programmer tests and specs depend on the existing `MemoryBar`.

### 3. Chip-like visual height with >= 48 dp touch target
- **Decision**: Add `CalcDimens.ActionChipHeight` (e.g., `36.dp`) in `CalcTokens.kt` and document it in `docs/design-system-gaps.md`. Render each action bar chip inside a `Box` or `Surface` with `minimumInteractiveComponentSize` / `heightIn(min = CalcDimens.KeyMinSize)` (48 dp) as the clickable target and a 36 dp visual surface inside, using `KeyRole.Function` (`1/x`, `x²`, `√`) and `KeyRole.Memory` (`MC`, `MR`, `M+`, `M-`, `MS`, `M`) colors.
- **Rationale**: Satisfies both the requested smaller chip-like height and the `calculator-design-system` >= 48 dp accessibility touch target requirement.

### 4. Test tags and compatibility
- **Decision**: Keep `testTag("key-ClearEntry")` or `testTag("key-Clear")` dynamically matching the active key (`Key.ClearEntry` when `canClearEntry` is true, `Key.Clear` when false), or add a stable `key-ClearToggle` tag if needed; keep `mc`, `mr`, `mplus`, `mminus`, `ms`, `memory-list` tags on the action bar chips so existing memory test flows continue to work (using `performScrollTo()` when off-screen).
- **Rationale**: Minimizes churn in `CalculatorFlowTest` while accurately reflecting the active `CE`/`C` semantics.

## Risks / Trade-offs

- **Horizontal scroll discoverability in `StandardActionBar`**: Chips past the right edge (e.g., `MS`, `M` on narrow 360 dp screens) may require scrolling. → **Mitigation**: Order `1/x`, `x²`, `√` first or `MC..M` cleanly with compact horizontal padding (`contentPadding`) so partial chips peek at the right edge as a scroll affordance, and verify with Compose UI tests.
- **Smart `CE/C` behavior after `=`**: Pressing `CE` after `=` in Microsoft Calculator resets the display to `0`, whereas `C` clears the expression too. → **Mitigation**: Verify `CalculatorEngine.isInInput` / `hasCurrentEntry` behavior against existing `session-vectors.tsv` and unit-test `canClearEntry` transitions explicitly.
