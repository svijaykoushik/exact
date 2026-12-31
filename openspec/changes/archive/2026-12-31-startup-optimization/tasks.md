# Tasks

## 1. Lazy Non-Initial-Mode Initialization

- [x] 1.1 Update `CalculatorScreen` in `app/src/main/java/io/github/svijaykoushik/exact/shell/CalculatorScreen.kt` to defer `ConverterViewModel` creation until `converting` (`appMode == AppMode.Converter`) is true, while preserving locale refresh (`refreshLocale`) and testability
- [x] 1.2 Run unit tests (`./gradlew :app:testDebugUnitTest` or existing JVM tests) and verify `ConverterScreen` still opens and switches modes without regression

## 2. Baseline Profile Integration

- [x] 2.1 Add `androidx.profileinstaller:profileinstaller` to `gradle/libs.versions.toml` and `app/build.gradle.kts`
- [x] 2.2 Generate/curate `app/src/main/baseline-prof.txt` covering Exact's cold-start Compose, Material3, `EvenTheme`, `MainActivity`, `CalculatorScreen`, and `StandardKeypad` hot paths
- [x] 2.3 Build `:app:assembleRelease` and verify `assets/dexopt/baseline.prof` and `assets/dexopt/baseline.profm` are packaged in `app-release.apk`

## 3. On-Device Verification

- [x] 3.1 Install `app-release.apk` on `26fd75ae1220`, verify `speed-profile` compilation (`cmd package compile -m speed-profile -f io.github.svijaykoushik.exact`), and run `python3 tools/benchmark/run.py --skip-modes --iterations 5 --warmup 1` to confirm cold-start improvement over the `699 ms` (`verify`) baseline
