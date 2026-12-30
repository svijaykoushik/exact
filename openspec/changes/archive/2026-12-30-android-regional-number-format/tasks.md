# Tasks

## 1. Live Localization Update in `calc-core`

- [x] 1.1 Make `LocaleResourceProvider` read from an updatable `LocalizationSettings` reference and add `CalculatorManager.settingsChanged()` to invoke `CalcEngine.settingsChanged()` on initialized engines; verify `:calc-core:test` compiles and passes.
- [x] 1.2 Add `CalculatorSession.updateSettings(newSettings: LocalizationSettings): CalculatorState` to update the active settings, trigger `manager.settingsChanged()`, and return the refreshed state without resetting entry, memory, or history; add unit tests in `SessionTest` covering `en-US` to `en-IN` (`3;2;0` grouping) and `de-DE` updates and verify `:calc-core:test` passes.

## 2. Android ICU Locale Provider & ViewModel Integration

- [x] 2.1 Create `AndroidLocaleProvider.localeData(locale: Locale): LocaleData` in `app/` using `android.icu.text.DecimalFormatSymbols` and `android.icu.text.DecimalFormat` (reading primary and secondary grouping sizes, e.g. `3;2;0` for `en-IN`); add unit/instrumented tests for `en-US`, `en-IN`, and `de-DE` and verify `:app:testDebugUnitTest` passes.
- [x] 2.2 Update `CalculatorViewModel` and `ConverterViewModel` (including `Factory` and `refreshLocale(locale: Locale)`) to use `Locale.getDefault(Locale.Category.FORMAT)` and `AndroidLocaleProvider`, expose `decimalSeparator` as state, and refresh `LocalizationSettings` on configuration changes in `MainActivity` / `CalculatorScreen`; add tests verifying locale refresh preserves calculation state and verify `:app:testDebugUnitTest` and `:app:verifyAppBoundary` pass.

## 3. On-Device Verification

- [x] 3.1 Assemble debug and androidTest APKs, install and run instrumented tests on the connected `en-IN` device (`adb shell am instrument ...`) and verify `100000` displays as `1,00,000` on-device.
