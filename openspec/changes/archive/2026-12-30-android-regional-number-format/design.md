# Design

## Context

See `proposal.md` for motivation. Currently `CalculatorViewModel.Factory` and `ConverterViewModel.Factory` read `Locale.getDefault()` once at creation time and pass it to `JvmLocaleProvider.localeData()`, which uses `java.text.DecimalFormat` (single grouping size only). `calc-core` must remain pure Kotlin/JVM with no Android dependencies.

## Goals / Non-Goals

**Goals:**
- Read device number separators, digit symbols, and primary + secondary grouping (e.g. `3;2;0` for `en-IN`) using Android's `android.icu.text` APIs in `app/`.
- Use `Locale.getDefault(Locale.Category.FORMAT)` so regional formatting preferences apply even when they differ from the display locale.
- Refresh `LocalizationSettings` in both `CalculatorViewModel` and `ConverterViewModel` when the activity recreates after a locale/region configuration change, preserving active calculation, memory, and history.

**Non-Goals:**
- Adding an in-app locale/separator override UI (follows device regional settings only).
- Changing `JvmLocaleProvider` in `calc-core` to use reflection or Android APIs.
- Persisting calculator state across process death.

## Decisions

1. **Android ICU provider in `app/` (`AndroidLocaleProvider`)**
   - **Decision**: Add `AndroidLocaleProvider.localeData(locale: Locale): LocaleData` in `app/` using `android.icu.text.DecimalFormatSymbols.getInstance(locale)` and `android.icu.text.NumberFormat.getInstance(locale) as? android.icu.text.DecimalFormat`.
   - **Grouping mapping**: If `!format.isGroupingUsed || format.groupingSize <= 0`, emit `"0;0"`. If `format.secondaryGroupingSize > 0 && format.secondaryGroupingSize != format.groupingSize`, emit `"${format.groupingSize};${format.secondaryGroupingSize};0"`. Otherwise emit `"${format.groupingSize};0"`.
   - **Rationale**: `android.icu.text` is available from API 24 (`minSdk` is 26) and exposes `secondaryGroupingSize` needed for Indian grouping (`3;2;0`) as well as ICU regional/numbering extensions (`-u-nu-`, `-u-rg-`). Keeps `calc-core` pure JVM.
   - **Alternative considered**: Adding ICU reflection in `JvmLocaleProvider` — rejected to keep `calc-core` free of platform-specific reflection and aligned with the `locale-settings` spec.

2. **Formatting locale (`Locale.Category.FORMAT`)**
   - **Decision**: Pass `Locale.getDefault(Locale.Category.FORMAT)` to `AndroidLocaleProvider.localeData(...)` in both `CalculatorViewModel` and `ConverterViewModel`.
   - **Rationale**: Android separates `DISPLAY` and `FORMAT` locale categories; `Category.FORMAT` reflects the user's regional number formatting preference.

3. **Live settings update on `CalculatorSession` and `ViewModel`s**
   - **Decision**: Add `CalculatorSession.updateSettings(newSettings: LocalizationSettings): CalculatorState` and `CalculatorManager.settingsChanged()`, which updates the shared `LocaleResourceProvider` settings and invokes `CalcEngine.settingsChanged()` on each initialized engine (`standard`, `scientific`, `programmer`), then returns the refreshed `CalculatorState`.
   - **ViewModel refresh**: Expose `decimalSeparator` as a `StateFlow<Char>` on `CalculatorViewModel` (and `ConverterViewModel`), and call `refreshLocale(Locale.getDefault(Locale.Category.FORMAT))` when `MainActivity` / `CalculatorScreen` observes a configuration change, updating only when the resolved `LocaleData` actually differs.
   - **Alternative considered**: Recreating `CalculatorSession` on locale change — rejected because it would discard the active calculation, memory, and history.

## Risks / Trade-offs

- **Multi-character ICU separators** → `LocaleData` and `CalcEngine` store `decimalSeparator` and `groupSeparator` as single `Char` values. `android.icu.text.DecimalFormatSymbols.decimalSeparator` and `groupingSeparator` return `Char`, matching `LocaleData` (with fallback to `LocaleData.EN_US` if `DecimalFormatSymbols` throws).
- **ViewModel state observation** → Changing `CalculatorViewModel.decimalSeparator` from `Char` to `StateFlow<Char>` requires updating `CalculatorScreen` (and any unit/instrumented tests reading `vm.decimalSeparator`) to collect it as state.
