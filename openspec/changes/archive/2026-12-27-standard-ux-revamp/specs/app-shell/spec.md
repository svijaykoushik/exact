# Delta for app-shell

## ADDED Requirements

### Requirement: Standard 5x4 keypad layout
In Standard mode, the keypad SHALL use a 5x4 grid with the fifth row from the bottom holding `CE/C`, `Backspace`, `%`, and `÷` in that order from left to right, and the right-most column holding `÷`, `×`, `−`, `+`, and `=` from top to bottom.

#### Scenario: Standard grid rows
- **WHEN** Standard mode is shown
- **THEN** row 5 from the bottom contains `CE/C`, `Backspace`, `%`, and `÷` in order, rows 4 to 2 contain digits `7–9`, `4–6`, `1–3` with `×`, `−`, `+` on the right, and row 1 contains `±`, `0`, decimal separator, and `=`

### Requirement: Smart CE/C toggle in Standard mode
In Standard mode, `CE` and `C` SHALL be combined into a single key on row 5 from the bottom. When the session reports an active entry (`canClearEntry == true`), the key SHALL display `CE`, announce Clear Entry, and dispatch `Key.ClearEntry`. When no active entry is present or the calculator is in an error state, the key SHALL display `C`, announce Clear, and dispatch `Key.Clear`.

#### Scenario: Active entry shows CE and clears only the entry
- **WHEN** `1`, `2`, `+`, `3`, `4` are pressed in Standard mode
- **THEN** the smart clear key displays `CE`, and pressing it clears the entry to `0` while keeping `12 + ` in the expression and switching the key to `C`

#### Scenario: Cleared or error state shows C
- **WHEN** `1 / 0 =` produces an error in Standard mode
- **THEN** the smart clear key displays `C`, and pressing it clears the error and resets the expression

### Requirement: Standard scrollable action bar
In Standard mode, the unary operators `1/x`, `x²`, `√` and the memory operations (`MC`, `MR`, `M+`, `M-`, `MS`, and `M` on narrow windows) SHALL be placed in a single horizontally scrollable action bar above the 5x4 keypad instead of a separate `MemoryBar` and 6th keypad row. Scientific and Programmer modes SHALL keep their existing `MemoryBar` and keypads unchanged.

#### Scenario: Standard action bar items
- **WHEN** Standard mode is shown on a narrow window
- **THEN** `1/x`, `x²`, `√`, `MC`, `MR`, `M+`, `M-`, `MS`, and `M` are reachable in the horizontally scrollable action bar above the 5x4 grid

#### Scenario: Scientific and Programmer modes unchanged
- **WHEN** Scientific or Programmer mode is shown
- **THEN** the standard `MemoryBar` and existing mode keypads are displayed as before
