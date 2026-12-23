# Proposal

## Why

The repository is empty apart from OpenSpec and the reconnaissance report. Every later change (Ratpack port, engine, UI) needs a buildable multi-module Gradle project, a hard boundary that keeps `calc-core` free of Android/UI code, a working Even Design System dependency, and license handling for derived Microsoft code. Doing this first lets all later changes be verified with `./gradlew`.

## What Changes

- Create a Gradle (Kotlin DSL) multi-module project: `calc-core`, `calc-units`, `calc-dates` (pure Kotlin/JVM) and `app` (Android, `com.even.calculator`). The last three are empty skeletons with a smoke test.
- Add a version catalog and a Gradle wrapper (Gradle 9.3.1, the version the Even Design System itself builds with).
- Name the app "Calculator" for users (launcher label and on-screen title); the application id stays `com.even.calculator` and "Even Calc" remains the project/repository name.
- Wire the Even Design System (`com.even:even-design-system:1.0.0`, GitHub Packages) into `app` only, with credentials read from `~/.gradle/gradle.properties` or the environment. A minimal `EvenTheme { }` screen proves it resolves and compiles.
- Add an automated check that fails the build if `calc-core`, `calc-units` or `calc-dates` depend on Android or Compose artifacts.
- Add license scaffolding: `LICENSE-MICROSOFT` (Microsoft's MIT text), a `NOTICE` file, the required per-file header template for ported files, and a check that every file marked as ported carries it.
- Add the shared `testdata/` directory (empty, with a README on the golden-vector format to be defined in the next change).

No calculation code is written in this change.

## Capabilities

### New Capabilities
- `module-boundaries`: which modules exist, what each may depend on, and how the boundary between the pure-Kotlin engine modules and the Android app is enforced.
- `license-compliance`: how Microsoft-derived code is marked and how the MIT notices are preserved and verified.

### Modified Capabilities

(none)

## Impact

- New files only: Gradle build scripts, wrapper, version catalog, module skeletons, `LICENSE-MICROSOFT`, `NOTICE`, `testdata/`, a Gradle verification task.
- Dependencies introduced (all verified in the Even Design System repo at `ea5c919`): AGP 9.1.1, Kotlin 2.2.10, Compose BOM 2026.06.01, `com.even:even-design-system:1.0.0`. The design system exposes Glance (`androidx.glance:glance-appwidget:1.1.1`) as an `api` dependency, so it comes into `app` transitively.
- Requires GitHub Packages read access. The `svijaykoushik` `gh` login now has `read:packages`, and `com.even.even-design-system` 1.0.0 (POM and AAR) was verified present in the registry. Builds take credentials from `GITHUB_ACTOR`/`GITHUB_TOKEN` (e.g. `$(gh auth token --user svijaykoushik)`), so no PAT needs to be created or stored; a PAT in `gpr.user`/`gpr.key` remains the option for machines without `gh`.
- Constraints inherited from the design system: minSdk 26, compileSdk 36 (minor 1), JDK 17.
