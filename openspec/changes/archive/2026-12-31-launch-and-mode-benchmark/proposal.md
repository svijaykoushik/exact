# Proposal

## Why

We have no repeatable way to measure Exact's real-world launch latency or mode-switching responsiveness on physical Android hardware, nor how it compares against the OEM Xiaomi Calculator (`com.miui.calculator`). Without a release-parity, black-box benchmark harness, performance regressions and startup overhead remain invisible.

## What Changes

- Configure a minified, locally signable `release` build type in `app/build.gradle.kts` (R8 code shrinking and resource shrinking) so Exact can be benchmarked in release mode with compilation parity against `com.miui.calculator`.
- Add a host-side Python/ADB benchmark harness under `tools/benchmark/` that runs repeatable black-box measurements on a connected Android device for both `io.github.svijaykoushik.exact` (release) and `com.miui.calculator`:
  - **Cold start** (app bootup after `am force-stop`)
  - **Warm start** (cached process, Activity destroyed via Back -> foreground)
  - **Hot start** (backgrounded via Home -> foreground)
  - **First-run cold start** (optional diagnostic after clearing app data)
  - **Mode switching** (`Standard <-> Scientific`, `Calculator <-> Converter`, plus `Programmer` for Exact), measuring time from user tap on the mode item until the target mode appears (excluding navigation drawer open time)
- Output structured JSON and summary Markdown/CSV comparison reports (min, median, p90, max, and `gfxinfo` frame/jank metrics).

## Capabilities

### New Capabilities
- `performance-benchmarking`: Repeatable host-side ADB benchmark harness and release-parity build configuration for measuring app launch states (cold, warm/cached, hot/background-to-foreground, first-run) and mode-switching latency against an OEM baseline (`com.miui.calculator`).

### Modified Capabilities
<!-- None: existing app-shell and engine behavior are unchanged. -->

## Impact

- `app/build.gradle.kts` (and `app/proguard-rules.pro` if needed): `release` `buildType` with R8 minification/shrinking and local benchmark signing configuration.
- `tools/benchmark/`: New Python CLI + ADB/Perfetto/`gfxinfo` runner and report generator (no changes to `calc-core`, `calc-units`, `calc-dates`, or app UI code).
