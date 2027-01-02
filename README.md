# Exact

**Exact** is a calm, offline, ad-free open-source Android calculator with Standard, Scientific, Programmer (Beta), and Unit Converter modes. Its calculation engine is a pure Kotlin/JVM port of [Microsoft Calculator](https://github.com/microsoft/calculator)'s calculation semantics (MIT), bringing familiar, predictable Windows Calculator behavior to Android alongside a Jetpack Compose UI built on the Even Design System.

## Download

- **Latest Release (APK & release notes):** [GitHub Releases](https://github.com/svijaykoushik/exact/releases/latest)
- **Direct APK download:** [exact-release.apk](https://github.com/svijaykoushik/exact/releases/latest/download/exact-release.apk)
- **Product Website:** [svijaykoushik.github.io/exact](https://svijaykoushik.github.io/exact/)

Requires Android 8.0+. Exact requests no internet permission, contains no ads or analytics, and does not sync data. (Package ID: `io.github.svijaykoushik.exact`)

## Screenshots

<table>
  <tr>
    <td align="center"><img src="site/screenshots/standard-light.png" width="180" alt="Standard mode" /><br /><sub>Standard</sub></td>
    <td align="center"><img src="site/screenshots/scientific-light.png" width="180" alt="Scientific mode" /><br /><sub>Scientific</sub></td>
    <td align="center"><img src="site/screenshots/programmer-light.png" width="180" alt="Programmer (Beta) mode" /><br /><sub>Programmer (Beta)</sub></td>
    <td align="center"><img src="site/screenshots/converter-light.png" width="180" alt="Unit Converter mode" /><br /><sub>Unit Converter</sub></td>
  </tr>
</table>

## Features

### Four offline modes
- **Standard:** Everyday arithmetic with smart `CE`/`C` clearing, quick reciprocals/squares/roots, memory controls, tap-to-recall in-session history, and long-press copy and paste.
- **Scientific:** Operator precedence, parentheses, `DEG`/`RAD`/`GRAD` angle units, `F-E` scientific notation, and `Trigonometry` (`2ⁿᵈ`/`hyp`) and `Functions` flyouts.
- **Programmer (Beta):** Simultaneous `HEX`, `DEC`, `OCT`, and `BIN` readouts, 64/32/16/8-bit word sizes (`QWORD`, `DWORD`, `WORD`, `BYTE`), bitwise, shift, and rotate operations, and an interactive bit-toggle panel.
- **Unit Converter:** Offline conversions across 12 categories (Volume, Length, Weight and mass, Temperature, Energy, Area, Speed, Time, Power, Data, Pressure, and Angle) with unit pickers, instant swap, and regional unit defaults.

### Inherited vs. original to Exact
- **Inherited from Microsoft Calculator semantics:** Arbitrary-precision rational arithmetic (preventing binary floating-point drift), keystroke-driven state machine behavior, and unit-conversion formulas and regional defaults.
- **Original to Exact:**
  - **Zero-dead-zone touch routing:** Taps in the gaps or outer corners between keypad buttons route to the nearest key.
  - **Differentiated haptics:** Short tap pulses for digits and operators, and a longer pulse for destructive clears (`C`, `CE`, `MC`, delete).
  - **Optional Key sounds:** Off by default in the navigation drawer, with **Beep** or **Music** modes (pitched notes for digits, distinct operator tones, and a falling tone on clear, played on the media volume stream).
  - **Locale & theme integration:** Automatic regional number formatting from the device locale and warm Light and Dark themes via the Even Design System.

## Architecture

| Module | Kind | Purpose |
|---|---|---|
| `calc-core` | pure Kotlin/JVM | Arbitrary-precision arithmetic, calculator engine and manager |
| `calc-units` | pure Kotlin/JVM | Unit conversion (port of Microsoft Calculator's converter: 12 categories, regional default units) |
| `calc-dates` | pure Kotlin/JVM | Date calculations (engine module; UI deferred) |
| `app` | Android | Jetpack Compose UI using `io.github.svijaykoushik:even-design-system` |

The three engine modules (`calc-core`, `calc-units`, `calc-dates`) must never depend on Android or Compose; `./gradlew verifyModuleBoundaries` enforces this automatically. Project specifications live in [`openspec/`](openspec/), and background architecture notes are in [`docs/reconnaissance-report.md`](docs/reconnaissance-report.md).

## Build from source

### Prerequisites
- JDK 17
- Android SDK with platform `android-36.1` (`compileSdk 36`, minor 1) and build-tools; set `ANDROID_HOME` or `sdk.dir` in `local.properties`
- Gradle is provided by the wrapper (`9.3.1`)

### Clone, build, and test

```sh
git clone https://github.com/svijaykoushik/exact.git && cd exact
./gradlew :calc-core:test :calc-units:test :calc-dates:test   # engine tests only (no Android SDK needed)
./gradlew build                                               # everything, including the app and checks
./gradlew check                                               # includes verifyModuleBoundaries and verifyLicenseHeaders
```

For MIUI/Xiaomi instrumented test workarounds and testing an unpublished local `even-design-system` checkout, see [docs/development-notes.md](docs/development-notes.md).

## Contributing

Bug reports, ideas, and pull requests are welcome.
- Open an issue for bugs or to discuss larger changes before writing code.
- Keep pull requests focused, preserve the pure-Kotlin module boundaries (`calc-core`, `calc-units`, `calc-dates`), and ensure `./gradlew check` passes before submitting.

## Licenses

Exact is licensed under the MIT License, Copyright (c) 2026 Vijaykoushik, S. See [`LICENSE`](LICENSE).

Code derived from Microsoft Calculator is MIT-licensed, Copyright (c) Microsoft Corporation. See [`LICENSE-MICROSOFT`](LICENSE-MICROSOFT), [`NOTICE`](NOTICE), and [`docs/derived-file-header.md`](docs/derived-file-header.md). `./gradlew verifyLicenseHeaders` enforces the license files and per-file headers. The Microsoft notice is also shown in the app.
