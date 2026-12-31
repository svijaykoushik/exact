# Proposal

## Why

On physical hardware (`M2010J19SI`, Android 12), Exact's release cold boot takes `699 ms` under default `verify` compilation compared to `366 ms` for the OEM Xiaomi Calculator (`com.miui.calculator`). Benchmarking with full AOT (`-m speed`) reduced Exact's cold boot by `226 ms` (`473 ms`), proving that most of the gap comes from uncompiled Jetpack Compose / Material3 / `EvenTheme` startup paths plus eager initialization of non-initial-mode dependencies.

## What Changes

- Add Jetpack `profileinstaller` (`androidx.profileinstaller:profileinstaller`) and a curated/generated `app/src/main/baseline-prof.txt` covering Exact's cold-start Compose, Material3, `EvenTheme`, `CalculatorScreen`, `StandardKeypad`, and mode-switching hot paths so ART pre-compiles them at install time.
- Defer `ConverterViewModel` creation in `CalculatorScreen` until `AppMode.Converter` is active (`converting == true`), avoiding eager `UnitConverter` / `ConverterViewModel.Factory` initialization during Standard/Scientific/Programmer cold start.
- Verify release cold/warm/hot launch latency on `26fd75ae1220` using the `tools/benchmark/run.py` harness against the `699 ms` (`verify`) baseline.

## Capabilities

### New Capabilities
- `app-startup`: Install-time AOT Baseline Profile compilation and deferred non-initial-mode ViewModel initialization to minimize cold, warm, and hot launch latency without altering calculation or UI semantics.

### Modified Capabilities
<!-- None: existing app-shell, calculator-session, and unit-converter-screen functional requirements remain unchanged. -->

## Impact

- `gradle/libs.versions.toml` and `app/build.gradle.kts`: Add `androidx.profileinstaller:profileinstaller`.
- `app/src/main/baseline-prof.txt` (or Baseline Profile module/rules): Pre-compiled hot startup classes and methods packaged into the release APK.
- `app/src/main/java/io/github/svijaykoushik/exact/shell/CalculatorScreen.kt`: Lazy `ConverterViewModel` creation only when `appMode == AppMode.Converter`.
- `app/src/main/java/io/github/svijaykoushik/exact/MainActivity.kt` (optional): `ReportDrawn` / `reportFullyDrawn()` if needed for TTFD verification without delaying the splash screen.
