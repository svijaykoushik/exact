# Spec Delta

## MODIFIED Requirements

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

## ADDED Requirements

### Requirement: Clearable entry flag
`CalculatorState` SHALL hold whether the engine currently has an active entry that can be cleared by `ClearEntry` (`canClearEntry`).

#### Scenario: Flag follows the entry
- **WHEN** a digit is being entered in Standard mode
- **THEN** `canClearEntry` is `true`
