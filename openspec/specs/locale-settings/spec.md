# locale-settings Specification

## Purpose

Locale data used by calculator text: digit symbols, separators, grouping, and conversion of numbers between the user's digits and ASCII digits.

## Requirements

### Requirement: Locale data and defaults
`LocaleData` SHALL hold the ten digit symbols, the decimal separator, the group separator, the grouping string (e.g. `3;0`, `3;2;0`), the list separator and the resolved locale name. The default SHALL be the Microsoft fallback: ASCII digits, `.`, `,`, `3;0`, `,` and `en-US`.

#### Scenario: Default
- **WHEN** default settings are created
- **THEN** the name is `en-US`, the decimal separator is `.`, the group separator is `,`, the grouping is `3;0`, and the digits are `0` to `9`

### Requirement: Digits and separators
`LocalizationSettings` SHALL convert text between ASCII and localized digits as `LocalizeDisplayValue` and `GetEnglishValueFromLocalizedDigits` do. Going out, only ASCII digits are replaced. Coming back, localized digits become ASCII digits, the locale's decimal separator becomes `.` and other characters are kept; a locale named `en-US` returns the text unchanged.

#### Scenario: Arabic digits out
- **WHEN** `A123` is localized with Arabic-Indic digits
- **THEN** the result is `A` followed by U+0661, U+0662, U+0663

#### Scenario: Arabic digits in
- **WHEN** `A` followed by U+0661 U+0662 U+0663 is converted back
- **THEN** the result is `A123`

#### Scenario: Decimal separator in
- **WHEN** a locale with `,` as decimal separator converts `1,5`
- **THEN** the result is `1.5`

#### Scenario: en-US unchanged
- **WHEN** `1,5` is converted back in the en-US locale
- **THEN** the result is `1,5`

### Requirement: Digit predicates and separator removal
`RemoveGroupSeparators` SHALL remove spaces and the group separator. `IsEnUsDigit` SHALL accept `0` to `9` only, `IsLocalizedDigit` the locale's digit symbols, and `IsDigitEnUsSetting` SHALL tell whether the symbol of `0` is `0`.

#### Scenario: Separators removed
- **WHEN** `1 234,567` is cleaned with group separator `,`
- **THEN** the result is `1234567`

#### Scenario: Predicates
- **WHEN** `IsEnUsDigit` is asked about `/`, `0`, `9` and `:`
- **THEN** the answers are false, true, true and false

### Requirement: JVM provider
A provider SHALL build `LocaleData` for a `java.util.Locale` from `DecimalFormatSymbols`: the digit symbols from the zero digit, and the decimal and group separators from the symbols. Separators are single characters, as upstream reads only the first character. It SHALL fall back to the default for any value it cannot read.

#### Scenario: en-US
- **WHEN** the provider is asked for `en-US`
- **THEN** the data equals the default

### Requirement: Provider grouping
The provider SHALL give the grouping string from the primary group size of the locale's decimal format (`3;0`, or `0;0` when the locale does not group). `java.text` cannot report a secondary group size, so a shell that has the platform's ICU data supplies its own `LocaleData` for such locales.

#### Scenario: Secondary grouping is not read
- **WHEN** the provider is asked for `en-IN`
- **THEN** the grouping string is `3;0` and a caller-built `LocaleData` with `3;2;0` is used unchanged by the settings

#### Scenario: German separators
- **WHEN** the provider is asked for `de-DE`
- **THEN** the decimal separator is `,` and the group separator is `.`
