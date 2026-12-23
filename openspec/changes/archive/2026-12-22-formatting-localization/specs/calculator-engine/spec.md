# Spec Delta

## ADDED Requirements

### Requirement: Locale separators in the engine
A `CalculatorManager` built with `LocalizationSettings` SHALL answer the engine's `sDecimal`, `sThousand` and `sGrouping` strings from them and every other string as before, so that digit grouping, the decimal symbol typed and shown, and the input limit use the locale's separators. A manager built without settings SHALL behave as before. The digits of the display remain ASCII; converting them is the caller's step.

#### Scenario: Decimal comma
- **WHEN** the settings have `,` as decimal separator and `1`, `.`, `5` are entered
- **THEN** the primary display shows `1,5`

#### Scenario: Indian grouping
- **WHEN** the settings have `,` as group separator and grouping `3;2;0` and `1234567` is entered
- **THEN** the primary display shows `12,34,567`

#### Scenario: Default unchanged
- **WHEN** a manager is built without settings
- **THEN** every committed vector replays with zero differences
