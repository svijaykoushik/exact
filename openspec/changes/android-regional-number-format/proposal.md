# Proposal

## Why

The Android app currently reads device number formatting via `JvmLocaleProvider.localeData(Locale.getDefault())`, which uses `java.text.DecimalFormat` and the display locale. On devices with non-uniform grouping (such as `en-IN`, verified on-device where `100000` formats as `100,000` instead of `1,00,000`), devices with a formatting region different from the display language, or when regional settings change while the app is in memory, the device's regional default number separators and grouping do not apply.

## What Changes

- Add an Android ICU-backed `LocaleData` provider in `app/` using `android.icu.text.DecimalFormatSymbols` and `android.icu.text.DecimalFormat` (reading both primary and secondary grouping sizes, e.g. `3;2;0`) for the device's formatting locale (`Locale.getDefault(Locale.Category.FORMAT)`).
- Wire both `CalculatorViewModel` and `ConverterViewModel` to use the Android ICU locale provider instead of `JvmLocaleProvider.localeData(Locale.getDefault())`.
- Support refreshing `LocalizationSettings` on an active `CalculatorSession` (triggering `CalcEngine.settingsChanged()` across engines) and in `ConverterViewModel` when the device's formatting locale changes across configuration changes, without losing calculation, memory, or history state.

## Capabilities

### New Capabilities

<!-- None -->

### Modified Capabilities

- `app-shell`: Build `LocalizationSettings` from the device's formatting locale (`Locale.Category.FORMAT`) using Android ICU formatting data (including secondary grouping), and refresh `LocalizationSettings` when the device's formatting locale changes across configuration changes.
- `calculator-session`: Allow updating `LocalizationSettings` on an active `CalculatorSession` so the engine refreshes separators and grouping without resetting the session.

## Impact

- `app/`: New Android ICU locale provider, updates to `CalculatorViewModel`, `ConverterViewModel`, and `MainActivity` (to detect formatting-locale changes on configuration updates), plus unit/instrumented tests.
- `calc-core/`: Minor addition to `CalculatorSession` / `CalculatorManager` (and `LocaleResourceProvider`) to update `LocalizationSettings` and invoke `CalcEngine.settingsChanged()` on initialized engines; `calc-core` remains pure Kotlin/JVM with no Android dependencies.
