# Spec Delta

## MODIFIED Requirements

### Requirement: Public surface
`calc-core` SHALL expose only the `session` package (and the locale and paste packages it uses) as public; the manager, engine, Ratpack and callback types SHALL stay `internal`. A session SHALL be created for a mode (Standard, Scientific or Programmer) and `LocalizationSettings`, and SHALL NOT touch Android or threads: every call is synchronous and returns the new state.

#### Scenario: Engine hidden
- **WHEN** an app module source file refers to `CalculatorManager` or `CalcEngine`
- **THEN** it does not compile

#### Scenario: Synchronous
- **WHEN** `press(Key.Digit(2))`, `press(Key.Add)`, `press(Key.Digit(3))` and `press(Key.Equals)` are called in order
- **THEN** the last returned state has primary text `5`

### Requirement: Paste
`paste(text)` SHALL validate the text with `CopyPasteValidator` for the current mode (and, in programmer mode, the current radix and word size) and, when accepted, enter it as the Microsoft app does (the entry is cleared, then each character is mapped to a key with the negate handling of `OnPaste`). Text that is not accepted SHALL show the error "Invalid input" on the display, as the Microsoft app does, and the result SHALL say that the paste was rejected.

#### Scenario: Accepted
- **WHEN** `12+3` is pasted in standard mode
- **THEN** the state shows the expression `12 + ` and primary `3`

#### Scenario: Rejected
- **WHEN** `abc` is pasted
- **THEN** the result says rejected and the state shows the error `Invalid input`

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

## ADDED Requirements

### Requirement: Programmer state
`CalculatorState` SHALL hold the radix, the word size, the four radix renderings, the bits and the enabled digit keys (see `calculator-programmer`), with neutral values in the other modes.

#### Scenario: Neutral programmer fields
- **WHEN** the session is in standard mode
- **THEN** the radix is decimal, the renderings are empty and no bits are reported
