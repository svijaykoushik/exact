# calculator-session Specification

## Purpose

The public, UI-free API of a standard or scientific calculator: keys in, an immutable state out, with the view-model logic of the Microsoft app that does not depend on Windows.

## Requirements

### Requirement: Public surface
`calc-core` SHALL expose only the `session` package (and the locale and paste packages it uses) as public; the manager, engine, Ratpack and callback types SHALL stay `internal`. A session SHALL be created for a mode (Standard, Scientific or Programmer) and `LocalizationSettings`, and SHALL NOT touch Android or threads: every call is synchronous and returns the new state.

#### Scenario: Engine hidden
- **WHEN** an app module source file refers to `CalculatorManager` or `CalcEngine`
- **THEN** it does not compile

#### Scenario: Synchronous
- **WHEN** `press(Key.Digit(2))`, `press(Key.Add)`, `press(Key.Digit(3))` and `press(Key.Equals)` are called in order
- **THEN** the last returned state has primary text `5`

### Requirement: Faithful keys
Pressing the keys of a standard or scientific calculator through the session SHALL give the same primary text, expression text, error flag, memory list and history list as the Microsoft engine given the sequence the view model sends: the mode command, then the decimal radix, then the commands.

#### Scenario: Vector replay
- **WHEN** `session-vectors.tsv` is replayed through the session
- **THEN** every primary text, expression text, error flag, memory list and history list equals the recorded one

### Requirement: Session vectors
`testdata/session-vectors.tsv` SHALL be generated from the oracle by `tools/oracle/gen_session.py` from the standard and scientific vectors that use only session keys and operations, with the radix selection after the mode command. Vectors that press a key in an error SHALL be counted and not compared, because the view model clears the error first; tests of their own cover that.

#### Scenario: Reproducible
- **WHEN** `gen_session.py` runs twice
- **THEN** the two files are byte-identical

### Requirement: State content
`CalculatorState` SHALL hold the primary display text, the expression text, the error flag, the number of open parentheses, the memory strings, the history items (expression text and result text), the current mode, the angle mode, the exponential-format flag, a copy text, and whether the input limit was reached by the last key. Display text SHALL use the locale's digits and separators, and the state SHALL be a value that compares equal when its content is equal.

#### Scenario: Arabic digits
- **WHEN** the session has Arabic-Indic settings and `1`, `2` are pressed
- **THEN** the primary text is the two Arabic-Indic digits and the copy text has ASCII digits and no group separators

#### Scenario: Active entry flag
- **WHEN** `1`, `2`, `+`, `3` are pressed in Standard mode
- **THEN** `canClearEntry` is `true`, and after `Key.ClearEntry` is pressed `canClearEntry` becomes `false`

#### Scenario: Error state clears entry flag
- **WHEN** `1`, `/`, `0`, `=` produces an error
- **THEN** `isError` is `true` and `canClearEntry` is `false`

### Requirement: Paste
`paste(text)` SHALL validate the text with `CopyPasteValidator` for the current mode (and, in programmer mode, the current radix and word size) and, when accepted, enter it as the Microsoft app does (the entry is cleared, then each character is mapped to a key with the negate handling of `OnPaste`). Text that is not accepted SHALL show the error "Invalid input" on the display, as the Microsoft app does, and the result SHALL say that the paste was rejected.

#### Scenario: Accepted
- **WHEN** `12+3` is pasted in standard mode
- **THEN** the state shows the expression `12 + ` and primary `3`

#### Scenario: Rejected
- **WHEN** `abc` is pasted
- **THEN** the result says rejected and the state shows the error `Invalid input`

### Requirement: Keys in an error
When a key is pressed while the display is in error, the session SHALL first clear the error, and SHALL go on with the key only if it is a digit, the decimal point, a hexadecimal digit A to F or a bit-edit command, as `IsRecoverableCommand` of the Microsoft view model decides.

#### Scenario: Operator after an error
- **WHEN** `1/0=` is entered and then Add is pressed
- **THEN** the error is cleared, the primary text is `0` and the expression is empty

#### Scenario: Digit after an error
- **WHEN** `1/0=` is entered and then `7` is pressed
- **THEN** the primary text is `7` and there is no error

#### Scenario: Hexadecimal digit after an error
- **WHEN** the hexadecimal radix is selected in programmer mode, `1/0=` is entered and then `A` is pressed
- **THEN** the primary text is `A` and there is no error

### Requirement: History and memory operations
The session SHALL offer: memorize, load, add to, subtract from and clear a memory item, clear all memory; select a history item (reloading its expression as the Microsoft app does), delete a history item, clear history. Indexes out of range SHALL be ignored with no state change, except that add and subtract on an empty memory store the value (or its negation), as the Microsoft app does. History positions count from the newest item (position 0).

#### Scenario: Select history
- **WHEN** `2+3=` is entered, `9` is entered, and the history item is selected
- **THEN** the expression of that item and its result `5` are shown, as `SelectHistoryItem` does

### Requirement: Mode change
Switching between Standard, Scientific and Programmer SHALL do what `SetCalculatorType` does: clear the error flag, set the decimal radix, set the mode's precision (16, 32 or 64 digits), keep the memory list and report it again, and show the history list of the target mode (none in programmer mode). The engine of the target mode keeps whatever calculation state it had.

#### Scenario: History per mode
- **WHEN** `1+1=` is entered in standard mode and the session switches to scientific mode
- **THEN** the scientific history is empty and switching back shows the standard item

#### Scenario: Memory kept
- **WHEN** a number is stored in standard mode and the mode is switched to scientific
- **THEN** the memory list still holds the number

#### Scenario: Programmer has no history
- **WHEN** `1+1=` is entered in standard mode and the session switches to programmer mode
- **THEN** the history list is empty

### Requirement: Programmer state
`CalculatorState` SHALL hold the radix, the word size, the four radix renderings, the bits and the enabled digit keys (see `calculator-programmer`), with neutral values in the other modes.

#### Scenario: Neutral programmer fields
- **WHEN** the session is in standard mode
- **THEN** the radix is decimal, the renderings are empty and no bits are reported

### Requirement: Clearable entry flag
`CalculatorState` SHALL hold whether the engine currently has an active entry that can be cleared by `ClearEntry` (`canClearEntry`).

#### Scenario: Flag follows the entry
- **WHEN** a digit is being entered in Standard mode
- **THEN** `canClearEntry` is `true`

### Requirement: Live localization update
`CalculatorSession` SHALL provide a synchronous method to replace its active `LocalizationSettings` and propagate the updated separators and grouping to initialized calculation engines, returning the refreshed `CalculatorState` without clearing the current calculation, memory, or history.

#### Scenario: Updating settings refreshes display without losing state
- **WHEN** `2`, `5`, `0`, `0`, `0`, `0` is entered in an `en-US` session and the session's settings are updated to `en-IN` (`3;2;0` grouping)
- **THEN** the returned `CalculatorState` formats the primary display as `2,50,000` and preserves the active entry and any stored memory or history
