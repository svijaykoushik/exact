# Design

## Context

Exact (`io.github.svijaykoushik.exact`) is a single-activity Jetpack Compose app (`MainActivity`, `CalculatorScreen`, `CalcNavigationDrawer`). Currently `app/build.gradle.kts` has no `release` `buildType`, so only debug builds are produced (`DEBUGGABLE`, `status=run-from-apk`). On the connected Xiaomi test device (`M2010J19SI`, Android 12 / API 31), `com.miui.calculator` (v12.3.71, `.cal.CalculatorActivity`) is a non-debuggable system release app compiled at `status=verify`.

## Goals / Non-Goals

**Goals:**
- Enable apples-to-apples black-box benchmarking of `exact` (minified release) against `com.miui.calculator` from the host over ADB.
- Cover all launch states: Cold Start, Warm Start (cached process, destroyed Activity), Hot Start (backgrounded to foreground), and optional First-Run Cold Start (`pm clear`).
- Measure mode-switching latency from tap-on-mode-item to target mode appearing/settling, explicitly excluding navigation drawer open time.
- Produce repeatable JSON + Markdown comparison reports with summary percentiles and `gfxinfo` frame/jank stats.

**Non-Goals:**
- Adding an AndroidX Macrobenchmark Gradle module inside the app (Macrobenchmark cannot directly instrument `com.miui.calculator` for identical black-box comparison; this can be added separately later if CI regression gating is desired).
- Modifying `com.miui.calculator` or adding production analytics/telemetry to `exact`.

## Decisions

1. **Host-side Python + ADB/Perfetto/`gfxinfo` harness under `tools/benchmark/`**
   - *Rationale:* A host-side Python 3 script (standard library only, no extra pip dependencies required) can drive both `io.github.svijaykoushik.exact` and `com.miui.calculator` identically via `adb shell`, `uiautomator dump` (to resolve tap coordinates dynamically), `am start -W`, `dumpsys gfxinfo`, and `perfetto`.
   - *Alternative considered:* AndroidX Macrobenchmark (`:benchmark` module). Rejected for this change because it only instruments `exact` directly and requires a separate benchmark APK; our primary goal is side-by-side comparison with `com.miui.calculator`.

2. **Mode-switch timing via Perfetto trace + `gfxinfo framestats`**
   - *Rationale:* `am start -W` only measures Activity launches, whereas mode switching in `exact` is an in-Activity Compose recomposition + `ModalNavigationDrawer` close animation, and in `com.miui.calculator` is a `ViewPager` tab switch or keypad swap (`btn_switch`). Capturing a short `perfetto` trace (`input`, `gfx`, `view`, `wm`, `am`) around `input tap x y` gives the exact monotonic timestamp delta from touch-up (`InputDispatcher`/`aq`) to `Choreographer#doFrame` / `SurfaceFlinger` frame completion for both first-changed-frame and animation-settled. `dumpsys gfxinfo <pkg> reset` + `framestats` provides complementary frame count and jank metrics.
   - *Fallback:* If `perfetto` is unavailable or restricted on a device, fall back to `atrace` or `gfxinfo` + `uiautomator` polling with an explicit caveat in the report.

3. **Release buildType with R8 and local benchmark signing**
   - *Rationale:* Benchmarking a debug Compose build against an OEM release app severely penalizes Compose. Adding `buildTypes { release { isMinifyEnabled = true; isShrinkResources = true; ... } }` in `app/build.gradle.kts` (with `proguard-rules.pro` if needed) ensures R8 optimization. Signing falls back to `signingConfigs.getByName("debug")` when no release keystore properties/env vars are supplied, keeping credentials out of the repo.

4. **ART Compilation Parity**
   - *Rationale:* `com.miui.calculator` runs with `status=verify` (`vdex`). Before running, the harness records both packages' `dumpsys package` compilation status and supports `--compile-mode {as-is,verify,speed}` (running `adb shell cmd package compile -m <mode> -f <pkg>`) so comparisons are apples-to-apples.

## Risks / Trade-offs

- **R8 stripping Compose/reflectively-used symbols** -> Verify `exact` release APK launches and passes all mode switches before benchmarking; add minimal keep rules in `app/proguard-rules.pro` if needed.
- **MIUI `uiautomator` / `input tap` restrictions** -> `openspec/config.yaml` notes MIUI `appops` (`SYSTEM_ALERT_WINDOW` / USB debugging security settings). If `input tap` is blocked by MIUI "USB debugging (Security settings)", document the required developer toggle clearly in the harness preflight check.
- **Drawer close animation vs. content swap in `exact`** -> `NavigationDrawer.kt` triggers `drawerState.close()` alongside `onMode(targetMode)`, so the new mode renders immediately behind the sliding drawer. Reporting both *first frame* and *animation settled* keeps the comparison transparent against MIUI's tab/keypad switch.
