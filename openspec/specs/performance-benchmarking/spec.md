# performance-benchmarking Specification

## Purpose

Repeatable host-side ADB benchmark harness and release-parity build configuration for measuring app launch states (cold, warm/cached, hot/background-to-foreground, first-run) and mode-switching latency against an OEM baseline (`com.miui.calculator`).

## Requirements

### Requirement: Release build parity for benchmarking
The app module SHALL provide a `release` build type with R8 code shrinking and resource shrinking enabled, signable locally for on-device installation without committing signing credentials to the repository.

#### Scenario: Building and installing the release APK
- **WHEN** the developer builds the `release` variant with GitHub Packages credentials in environment variables
- **THEN** Gradle produces a minified, non-debuggable, signed APK installable on a physical Android device via `adb install -r`

### Requirement: Launch state benchmarking
The benchmark harness SHALL measure and report app launch latency across Cold Start (process killed via force-stop), Warm Start (process cached in memory with Activity destroyed via Back), and Hot Start (Activity and process backgrounded via Home) for both `io.github.svijaykoushik.exact` and `com.miui.calculator`, and SHALL optionally support First-Run Cold Start (after clearing app data).

#### Scenario: Cold, warm, and hot launch iterations
- **WHEN** the user runs the launch benchmark against both packages for N configured iterations (with warmup runs excluded from summary stats)
- **THEN** the harness records `TotalTime` (and `ThisTime` / `Displayed` when available) for each iteration, verifies process survival via PID for Warm and Hot runs, and outputs min, median (p50), p90, and max in milliseconds

#### Scenario: Warm or hot run invalidated by process death
- **WHEN** the target package process PID is missing or changes between backgrounding/Back and relaunch during a Warm or Hot iteration
- **THEN** the harness flags the iteration as invalid (process killed by system) and excludes it from Warm/Hot statistics rather than mixing a Cold start into Warm/Hot results

### Requirement: Mode-switching latency benchmarking excluding drawer open time
The benchmark harness SHALL measure mode-switching latency from the user tapping a target mode entry until the target mode UI appears and settles, excluding any prior step required to open a navigation drawer, for comparable pairs (`Standard <-> Scientific`, `Calculator <-> Converter`) in both apps and `Programmer` transitions in Exact.

#### Scenario: Switching modes in Exact without counting drawer open
- **WHEN** the harness benchmarks a mode transition in Exact (e.g., `Standard` to `Scientific`)
- **THEN** it opens the navigation drawer as an untimed setup step, resets frame stats, taps the target mode item, and measures elapsed time from the tap event until the target mode UI is rendered and transition frames settle

#### Scenario: Switching modes in MIUI Calculator
- **WHEN** the harness benchmarks `Standard <-> Scientific` (`btn_switch`) or `Calculator <-> Converter` (`iv_tab_life` / `iv_tab_cal`) in `com.miui.calculator`
- **THEN** it taps the corresponding control and measures elapsed time from the tap event until the target mode UI is rendered and transition frames settle

### Requirement: Compilation parity and structured comparison reporting
The benchmark harness SHALL verify and optionally normalize ART dexopt compilation mode across both apps before benchmarking, and SHALL emit both machine-readable JSON and a human-readable Markdown summary comparing Exact against `com.miui.calculator`.

#### Scenario: Generating a comparison report
- **WHEN** a benchmark run completes
- **THEN** the harness writes a timestamped JSON result file (raw samples, device metadata, compilation status, `gfxinfo` frame/jank metrics) and a Markdown comparison table
