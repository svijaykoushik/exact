# Proposal

## Why

The project now has an official name, **Exact** (`exact` where lowercase is conventional), replacing the working name **Even Calc** (`even-calc`). Aligning the repository, Gradle project name, Android application ID/namespace, Kotlin packages, verification rules, and documentation around **Exact** / `io.github.svijaykoushik.exact` while keeping the user-facing display name **Calculator** gives the project a consistent identity.

## What Changes

- **Project & Repository Identity**: Rename project references from `Even Calc` / `even-calc` to `Exact` / `exact` (including `settings.gradle.kts` `rootProject.name`, `README.md`, `NOTICE`, `docs/`, and the GitHub repository `svijaykoushik/even-calc` → `svijaykoushik/exact` plus local `origin` remote).
- **Android Application & Kotlin Packages** (**BREAKING** for installed debug APKs / package IDs): Change Android `namespace` and `applicationId` in `app/build.gradle.kts` from `com.even.calculator` to `io.github.svijaykoushik.exact`, and relocate all Kotlin/Java source and test packages across `app`, `calc-core`, `calc-units`, and `calc-dates` from `com.even.calculator.*` to `io.github.svijaykoushik.exact.*`.
- **Build Verification & Code Generators**: Update `build.gradle.kts` (`derivedPackages`, `derivedFiles`, `verifyAppBoundary`) and `tools/` code generators (`tools/app/gen_keytable.py`, `tools/oracle/gen_*.py`) to use `io.github.svijaykoushik.exact`.
- **OpenSpec & Documentation**: Update `openspec/config.yaml`, `openspec/specs/module-boundaries/spec.md`, `README.md`, `calc-core/README.md`, `calc-units/README.md`, and `docs/reconnaissance-report.md` (preserving historical context where appropriate while noting the official name).
- **Unchanged**: The user-facing display name (`app_name` = `"Calculator"` in `app/src/main/res/values/strings.xml`) and the external `Even Design System` dependency (`com.even:even-design-system`, `svijaykoushik/even-design-system`, `com.even.designsystem.*`) remain unchanged.

## Capabilities

### New Capabilities

### Modified Capabilities
- `module-boundaries`: Change required Android `applicationId` and `namespace` from `com.even.calculator` to `io.github.svijaykoushik.exact` (retaining `"Calculator"` as the display name), update `Purpose` from `Even Calc` to `Exact`, and update package names in the `App uses the session API only` scenarios to `io.github.svijaykoushik.exact.*`.

## Impact

- **Modules**: `app`, `calc-core`, `calc-units`, `calc-dates`, root `build.gradle.kts`, `settings.gradle.kts`.
- **Tools**: `tools/app/gen_keytable.py`, `tools/oracle/gen_commandsk.py`, `tools/oracle/gen_enginestrings.py`, `tools/oracle/gen_ratconst.py`, `tools/oracle/gen_units.py`.
- **Docs & Config**: `README.md`, `NOTICE`, `calc-core/README.md`, `calc-units/README.md`, `docs/reconnaissance-report.md`, `openspec/config.yaml`.
- **Git / GitHub**: Rename `svijaykoushik/even-calc` to `svijaykoushik/exact` and update local git `origin` remote URL.
- **Compatibility**: Changing `applicationId` from `com.even.calculator` to `io.github.svijaykoushik.exact` means existing device installs of `com.even.calculator` will be treated as a separate app until uninstalled, and MIUI `appops` commands must target `io.github.svijaykoushik.exact` / `io.github.svijaykoushik.exact.test`.
