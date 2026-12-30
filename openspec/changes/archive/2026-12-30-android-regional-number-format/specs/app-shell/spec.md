# Spec Delta

## MODIFIED Requirements

### Requirement: Locale and theme
The app SHALL build its `LocalizationSettings` from the device's formatting locale (`Locale.Category.FORMAT`) using Android ICU formatting data (including secondary grouping such as `3;2;0`), SHALL refresh `LocalizationSettings` when the device's formatting locale changes across configuration changes without resetting calculation state, and SHALL follow the system light or dark theme through `EvenTheme`. The existing licenses screen SHALL remain reachable, from the navigation drawer.

#### Scenario: Licenses
- **WHEN** the user opens the navigation drawer and chooses open-source licenses
- **THEN** the Microsoft MIT notice is shown

#### Scenario: Indian grouping from formatting locale
- **WHEN** the device formatting locale is `en-IN`
- **THEN** `LocalizationSettings` uses `.` as decimal separator, `,` as group separator, and `3;2;0` grouping so `100000` displays as `1,00,000`

#### Scenario: Format locale differs from display locale
- **WHEN** the device display locale is `en-US` and the formatting locale (`Locale.Category.FORMAT`) is `de-DE`
- **THEN** the calculator and unit converter use `,` as the decimal separator and `.` as the group separator

#### Scenario: Formatting locale changes while ViewModel is alive
- **WHEN** the device formatting locale changes and the activity recreates
- **THEN** the calculator and unit converter update their displayed separators and grouping while preserving active calculation, memory, and history
