# app-startup Specification

## Purpose

Install-time Baseline Profile AOT compilation and deferred non-initial-mode initialization to minimize cold, warm, and hot launch latency without altering calculation or UI semantics.

## Requirements

### Requirement: Baseline Profile packaged in release builds
The release APK SHALL package an ART Baseline Profile and `androidx.profileinstaller` so startup-critical Compose, Material3, `EvenTheme`, and calculator shell methods are AOT-compiled at install or profile-install time.

#### Scenario: Release APK includes binary baseline profile
- **WHEN** the developer builds `:app:assembleRelease`
- **THEN** the resulting APK contains `assets/dexopt/baseline.prof` and `assets/dexopt/baseline.profm`

#### Scenario: Profile-guided compilation reduces cold start latency
- **WHEN** the release APK is installed and compiled using its Baseline Profile (`speed-profile`) on a physical Android device
- **THEN** cold start `TotalTime` improves materially over the unprofiled `verify` baseline (`699 ms` on `M2010J19SI`) without regressing Warm or Hot launch times

### Requirement: Deferred initialization of non-initial modes
The calculator shell SHALL defer constructing mode-specific ViewModels that are not active on launch (such as `ConverterViewModel` when launching in `Standard`, `Scientific`, or `Programmer` mode) until the user switches to that mode.

#### Scenario: Cold start in Standard mode skips ConverterViewModel creation
- **WHEN** the app launches with `appMode` set to `Standard`, `Scientific`, or `Programmer`
- **THEN** `ConverterViewModel` is not instantiated during initial composition

#### Scenario: Switching to Converter mode initializes and localizes ConverterViewModel
- **WHEN** the user switches to `Converter` mode
- **THEN** `ConverterViewModel` is created, receives the current formatting locale (`Locale.Category.FORMAT`), and renders the unit converter without losing calculator session state
