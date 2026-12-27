# Tasks

## 1. Engine Entry State (`calc-core`)

- [x] 1.1 Add `val canClearEntry: Boolean = false` to `CalculatorState` and populate it in `CalculatorSession.snapshot()` from the engine's active-entry state (false when `isError` is true or no entry is active). Verify existing `calc-core` tests pass (`./gradlew :calc-core:test`).
- [x] 1.2 Add unit tests in `calc-core` verifying `canClearEntry` across digit entry (`1`, `2`, `+`, `3` -> `true`), `Key.ClearEntry` (`false`), `Key.Equals`, and error states (`1 / 0 =` -> `false`). Verify `./gradlew :calc-core:test` passes.

## 2. Design Tokens & Chip Component (`app`)

- [x] 2.1 Add `ActionChipHeight` (e.g., `36.dp`) to `CalcDimens` in `CalcTokens.kt`, document the chip visual-height vs. 48 dp touch-target token in `docs/design-system-gaps.md`, and verify `DesignTokensTest` still passes (`./gradlew :app:testDebugUnitTest`).
- [x] 2.2 Implement a chip-height action button composable (or parameter on `CalcKey`) that renders a chip-height visual surface using `KeyRole` tokens (`KeyRole.Function` and `KeyRole.Memory`) inside a >= 48 dp interactive touch target with content descriptions and selected/disabled states. Verify unit tests pass (`./gradlew :app:testDebugUnitTest`).

## 3. Standard Mode Layout & Smart `CE/C` (`app`)

- [x] 3.1 Update `StandardKeypad.kt` to a 5x4 grid: row 5 (`CE/C`, `Backspace`, `%`, `÷`), row 4 (`7`, `8`, `9`, `×`), row 3 (`4`, `5`, `6`, `−`), row 2 (`1`, `2`, `3`, `+`), row 1 (`±`, `0`, decimal, `=`), keeping `KeyRole.Operator` (Sage Green) for `÷`, `×`, `−`, `+` and `KeyRole.Equals` for `=`.
- [x] 3.2 Wire the smart `CE/C` key in `StandardKeypad.kt` to `state.canClearEntry` (showing `CE` and dispatching `Key.ClearEntry` when true; showing `C` and dispatching `Key.Clear` when false), with appropriate content descriptions.
- [x] 3.3 Replace `MemoryBar` in `CalculatorScreen.kt` for `SessionMode.Standard` with a horizontally scrollable `StandardActionBar` containing `1/x`, `x²`, `√`, `MC`, `MR`, `M+`, `M-`, `MS`, and (on narrow windows) `M`, while leaving Scientific and Programmer modes unchanged.
- [ ] 3.4 Update and add Compose UI tests in `CalculatorFlowTest.kt` covering the Standard 5x4 layout, Sage Green operator selection, smart `CE/C` toggle behavior, and horizontally scrollable action bar (including >= 48 dp touch targets and memory operations). Verify `./gradlew :app:testDebugUnitTest` and (if an emulator/device is available) `./gradlew :app:connectedDebugAndroidTest` pass.
