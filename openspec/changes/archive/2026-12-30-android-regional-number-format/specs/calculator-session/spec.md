# Spec Delta

## ADDED Requirements

### Requirement: Live localization update
`CalculatorSession` SHALL provide a synchronous method to replace its active `LocalizationSettings` and propagate the updated separators and grouping to initialized calculation engines, returning the refreshed `CalculatorState` without clearing the current calculation, memory, or history.

#### Scenario: Updating settings refreshes display without losing state
- **WHEN** `2`, `5`, `0`, `0`, `0`, `0` is entered in an `en-US` session and the session's settings are updated to `en-IN` (`3;2;0` grouping)
- **THEN** the returned `CalculatorState` formats the primary display as `2,50,000` and preserves the active entry and any stored memory or history
