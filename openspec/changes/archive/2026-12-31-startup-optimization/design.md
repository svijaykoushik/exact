# Design

## Context

From `launch-and-mode-benchmark` measurements on `M2010J19SI` (Android 12, API 31):
- Under `status=verify` (no Baseline Profile), Exact Release cold start is `699 ms` vs. `366 ms` for `com.miui.calculator`.
- Under `-m speed` (full AOT), Exact Release cold start drops to `473 ms` (`-226 ms`), while Warm (`78 ms` vs `79 ms`) and Hot (`87 ms` vs `80 ms`) match MIUI.

Two startup bottlenecks were identified in `app/src/main/java/io/github/svijaykoushik/exact/`:
1. **No Baseline Profile:** Jetpack Compose, Material3, and `EvenTheme` classes are interpreted/JIT'd on cold start when the package is in `verify` state.
2. **Eager `ConverterViewModel` creation:** `CalculatorScreen` declares `converter: ConverterViewModel = viewModel(factory = ConverterViewModel.Factory())` as a default parameter, so `UnitConverter` and `ConverterViewModel` are constructed on every cold start even when `appMode != AppMode.Converter`.

## Goals / Non-Goals

**Goals:**
- Package a Baseline Profile (`app/src/main/baseline-prof.txt` + `androidx.profileinstaller:profileinstaller`) into the release APK so ART compiles startup hot paths into `speed-profile`.
- Defer `ConverterViewModel` creation in `CalculatorScreen` until `appMode == AppMode.Converter`.
- Measure the resulting `speed-profile` cold/warm/hot latency on `26fd75ae1220` via `tools/benchmark/run.py`.

**Non-Goals:**
- Rewriting the UI from Jetpack Compose to XML Views.
- Moving `CalculatorSession` / `AndroidLocaleProvider` initialization off the main thread in a way that delays first-frame content or shows a blank/placeholder screen (splash screen must still end on frame 1).

## Decisions

1. **Baseline Profile via `app/src/main/baseline-prof.txt` + `androidx.profileinstaller`**
   - *Rationale:* AGP 9.1.1 natively compiles `src/main/baseline-prof.txt` into `assets/dexopt/baseline.prof` during release builds without requiring a separate `:baselineprofile` Gradle test module. We can generate/curate rules from `adb shell cmd package dump-profiles` / Perfetto / Compose startup hot classes (`io.github.svijaykoushik.exact.**`, `com.even.designsystem.**`, `androidx.compose.**`, `androidx.activity.**`) and verify `baseline.prof` is packaged in `app-release.apk`.
   - *Alternative considered:* Adding a full Gradle Managed Device `:baselineprofile` module. Deferred because we have a physical MIUI test device (`26fd75ae1220`) and want minimal build-graph complexity first.

2. **Lazy `ConverterViewModel` inside `if (converting)` branch of `CalculatorScreen`**
   - *Rationale:* Moving `val converter: ConverterViewModel = viewModel(factory = ConverterViewModel.Factory())` inside `if (converting)` (while keeping an optional parameter or factory override for tests if needed, e.g. `converterProvider: @Composable () -> ConverterViewModel = { viewModel(factory = ConverterViewModel.Factory()) }`) avoids constructing `ConverterViewModel` and `UnitConverter` on Standard/Scientific/Programmer launches, while `LaunchedEffect(configuration)` inside `if (converting)` still refreshes locale whenever Converter is active or configuration changes.

## Risks / Trade-offs

- **Over-broad wildcard rules in `baseline-prof.txt`** -> Keep rules targeted to startup classes (`MainActivity`, `CalculatorScreen`, `StandardKeypad`, `CalcDisplay`, `CalcKey`, `CalculatorViewModel`, `EvenTheme`, and Compose runtime/UI/Material3 hot paths) so APK/odex size stays small.
- **UI tests passing a custom `ConverterViewModel`** -> Preserve testability in `CalculatorScreen` by accepting an optional `converter: ConverterViewModel? = null` (creating via `viewModel(factory = ...)` only when `converting && converter == null`).
