# Proposal

## Why

The engine already groups digits and uses a decimal and a group separator, but it only ever gets the en-US ones (`DefaultResourceProvider`), and nothing yet turns display text into the user's digits, reads text typed or pasted in those digits back into ASCII, or decides which pasted text a mode accepts. The Microsoft app does all three in the view-model layer (`LocalizationSettings`, `CopyPasteManager`). Every UI screen and the unit, date and currency changes depend on them, so they are fixed in pure Kotlin now, before any screen is written against them.

## What Changes

- Port the pure part of `LocalizationSettings` (digit symbols, decimal and group separators, grouping string, list separator, locale name; `LocalizeDisplayValue`, `GetEnglishValueFromLocalizedDigits`, `RemoveGroupSeparators`, the digit predicates). The Windows source of these values, `DecimalFormatter` and `GetLocaleInfoEx`, is replaced by a `LocaleData` value that a JVM provider fills from `java.util.Locale`; an en-US default equals the Microsoft fallback.
- Let a manager be built with `LocalizationSettings` so that the engine's `sDecimal`, `sThousand` and `sGrouping` strings come from the locale. With en-US nothing changes. Verified against the C++ engine run with the same separators.
- Port the pure part of `CopyPasteManager`: `ValidatePasteExpression`, `ExtractOperands`, `ExpressionRegExMatch`, `GetMaxOperandLengthAndValue`, `SanitizeOperand`, `TryOperandToULL`, `OperandLength` and the limits (512 characters, 100 operands, 16/32 digit operands, 4-digit exponents), with the view mode, number base, bit length and category group enumerations they need.
- Vector files may declare separators in their header; the oracle driver takes them as options.

Out of scope, with where it goes: clipboard access and key handling (UI), resource strings, `FormatMessage` text substitution and narrator text (UI shell), calendar, first day of week and currency fields of `LocalizationSettings` (date and currency changes), `NumberFormattingUtils` (units change), expression (de)serialization for saved history (persistence, with the UI).

## Capabilities

### New Capabilities
- `locale-settings`: locale data, digit and separator conversion, and the JVM provider.
- `paste-validation`: which pasted text each mode and base accepts and how it is cut into operands.

### Modified Capabilities
- `calculator-engine`: the separators and grouping the engine uses come from the locale.
- `golden-vectors`: a file header may declare separators.
- `reference-oracle`: the oracle can run with given separators.

## Impact

- `calc-core`: new package `localization` (`LocaleData`, `LocalizationSettings`, `JvmLocaleProvider`), new package `paste` (`CopyPasteValidator` and enums), small changes to `CalculatorManager` and `EngineText` (provider from locale), visibility of the provider.
- `tools/oracle`: `driver.cpp` separator options, `vectorfile.py` header directive, new generator `gen_locale.py`, `check.sh`.
- `testdata`: new `engine-locale-*.tsv` (four files) and `paste-cases.tsv`; existing files unchanged.
- No new dependencies; the JVM provider uses `java.text` and `java.util`, which Android also has.
