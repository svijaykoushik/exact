# Exact

Native Android calculator (Kotlin, `io.github.svijaykoushik.exact`). The calculation engine is a Kotlin/JVM
port of the calculation semantics of [Microsoft Calculator](https://github.com/microsoft/calculator)
(MIT); the UI uses the Even Design System with Jetpack Compose.

| Module | Kind | Purpose |
|---|---|---|
| `calc-core` | pure Kotlin/JVM | Arbitrary-precision arithmetic, calculator engine and manager |
| `calc-units` | pure Kotlin/JVM | Unit conversion (a port of Microsoft Calculator's converter: 12 categories, regional default units) |
| `calc-dates` | pure Kotlin/JVM | Date calculations |
| `app` | Android | Compose UI, uses `com.even:even-design-system` |

The three engine modules must never depend on Android/Compose; `./gradlew verifyModuleBoundaries`
enforces this. Project planning lives in `openspec/`; background in `docs/reconnaissance-report.md`.

## Key sounds

The navigation drawer offers **Key sounds**: Off (default), Beep or Music. Music plays a note for each
digit, a sound for each of `+ − × ÷ =`, a falling tone for clearing and a soft click for other keys.
Sounds use the media volume, so they are heard while the phone is on silent. This is an addition of
this app, not part of Microsoft Calculator.

## Prerequisites

- JDK 17
- Android SDK with platform `android-36.1` (compileSdk 36, minor 1) and build-tools; set `ANDROID_HOME`
  or `sdk.dir` in `local.properties`
- Gradle is provided by the wrapper (9.3.1)
- For the `app` module only: read access to the private Even Design System package on GitHub Packages.
  Use a GitHub account that can read `svijaykoushik/even-design-system` and whose token has
  `read:packages`. With the GitHub CLI:

  ```
  gh auth refresh -h github.com -s read:packages        # once, on the account to use
  GITHUB_ACTOR=<user> GITHUB_TOKEN=$(gh auth token --user <user>) ./gradlew build
  ```

  Without `gh`, create a token with `read:packages` and put `gpr.user` and `gpr.key` in
  `~/.gradle/gradle.properties`. Nothing needs to be stored in this repository.

## Build and test

```
./gradlew :calc-core:test :calc-units:test :calc-dates:test   # no credentials, no Android SDK needed
GITHUB_ACTOR=<user> GITHUB_TOKEN=... ./gradlew build           # everything, including the app and checks
./gradlew check                                               # includes verifyModuleBoundaries and verifyLicenseHeaders
```

Without credentials the engine modules still build and test; `:app` fails immediately with a message
naming the missing credentials.

### Instrumented tests on MIUI / Xiaomi devices

`./gradlew :app:connectedDebugAndroidTest` uninstalls the APKs after each run, which resets MIUI
background-popup permissions (`10021` / `SYSTEM_ALERT_WINDOW`) and causes Activity-launching tests to
hang waiting for focus. To run instrumented tests reliably on MIUI:

1. Build and install the APKs (accepting the on-device "Install via USB" prompt if shown):
   `adb install -r -t app/build/outputs/apk/debug/app-debug.apk` and `app-debug-androidTest.apk`
2. Grant background pop-up and overlay permissions:
   `adb shell appops set io.github.svijaykoushik.exact 10021 allow && adb shell appops set io.github.svijaykoushik.exact SYSTEM_ALERT_WINDOW allow` (and the same for `io.github.svijaykoushik.exact.test`)
   **Every reinstall resets this.** After the last install, grant it again and check that
   `adb shell appops get io.github.svijaykoushik.exact 10021` says `allow`; otherwise the run stalls on the home screen.
3. Run via `am instrument`:
   `adb shell am instrument -w -e timeout_msec 60000 io.github.svijaykoushik.exact.test/androidx.test.runner.AndroidJUnitRunner`

If the package cannot be fetched from GitHub Packages, an untested alternative is to run
`./gradlew :design-system:publishToMavenLocal` in a checkout of the design system and add
`mavenLocal { content { includeGroup("com.even") } }` to the repositories in `settings.gradle.kts`
locally (do not commit it).

## Licenses

Exact is licensed under the MIT License, Copyright (c) 2026 Vijaykoushik, S. See `LICENSE`.

Code derived from Microsoft Calculator is MIT-licensed, Copyright (c) Microsoft Corporation. See
`LICENSE-MICROSOFT`, `NOTICE` and `docs/derived-file-header.md`. `./gradlew verifyLicenseHeaders`
enforces the license files and per-file headers. The Microsoft notice is also shown in the app.
