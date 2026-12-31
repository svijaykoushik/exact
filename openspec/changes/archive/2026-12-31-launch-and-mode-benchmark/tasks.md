# Tasks

## 1. Release Build Parity

- [x] 1.1 Add `release` `buildType` in `app/build.gradle.kts` with `isMinifyEnabled = true`, `isShrinkResources = true`, `proguard-android-optimize.txt`, and local signing fallback (debug signing config when no release keystore env/properties are provided)
- [x] 1.2 Add `app/proguard-rules.pro` if needed and verify `./gradlew :app:assembleRelease` builds cleanly and installs/runs on the connected device (`26fd75ae1220`) without R8 runtime crashes

## 2. Host-Side Benchmark Harness (`tools/benchmark/`)

- [x] 2.1 Implement ADB device/preflight helper in `tools/benchmark/` (check authorized device, screen awake/unlocked, compilation status via `dumpsys package`, optional `cmd package compile` parity normalization, and `uiautomator` coordinate discovery)
- [x] 2.2 Implement launch benchmarks for both `io.github.svijaykoushik.exact` and `com.miui.calculator`: Cold Start (`am force-stop`), Warm Start (`KEYCODE_BACK` + PID verification), Hot Start (`KEYCODE_HOME` + PID verification), and optional First-Run Cold Start (`pm clear`)
- [x] 2.3 Implement mode-switch benchmarks (`Standard <-> Scientific`, `Calculator <-> Converter`, plus `Programmer` for Exact) using untimed drawer open for Exact, `perfetto`/`gfxinfo` capture around `input tap`, and tap-to-first-frame / tap-to-settled-UI extraction
- [x] 2.4 Implement JSON and Markdown comparison report generator (min, median/p50, p90, max, invalid-run counts, and `gfxinfo` frame/jank summary)

## 3. On-Device Verification & Baseline Run

- [x] 3.1 Verify on `26fd75ae1220` that `exact` (release) and `com.miui.calculator` both complete launch and mode-switch runs cleanly and produce a comparison report
