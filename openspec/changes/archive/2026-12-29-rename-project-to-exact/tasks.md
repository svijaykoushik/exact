# Tasks

## 1. Gradle & Build Configuration

- [x] 1.1 Update `settings.gradle.kts` (`rootProject.name = "exact"`), `app/build.gradle.kts` (`namespace = "io.github.svijaykoushik.exact"`, `applicationId = "io.github.svijaykoushik.exact"`), and `build.gradle.kts` (`derivedPackages`, `derivedFiles`, `verifyAppBoundary` regex to `io.github.svijaykoushik.exact`), keeping `strings.xml` `app_name` as `"Calculator"` and `Even Design System` coordinates unchanged; verify with `grep` that no `even-calc` or `com.even.calculator` remains in Gradle files.

## 2. Kotlin/Java Package Relocation

- [x] 2.1 Move source and test directory trees in `calc-core`, `calc-units`, and `calc-dates` from `com/even/calculator` to `io/github/svijaykoushik/exact`, update `package` and `import` declarations to `io.github.svijaykoushik.exact.*`, and update `calc-core/README.md` and `calc-units/README.md`; verify with `./gradlew :calc-core:test :calc-units:test :calc-dates:test`.
- [x] 2.2 Move source, unit test, and androidTest directory trees in `app` from `com/even/calculator` to `io/github/svijaykoushik/exact`, update `package`, `import`, and KDoc references to `io.github.svijaykoushik.exact.*`, and verify with `./gradlew check` (including `verifyModuleBoundaries`, `verifyLicenseHeaders`, `verifyAppBoundary`, and `:app:testDebugUnitTest` when GitHub Packages credentials are available).

## 3. Code Generators & Documentation

- [x] 3.1 Update code generators (`tools/app/gen_keytable.py`, `tools/oracle/gen_commandsk.py`, `tools/oracle/gen_enginestrings.py`, `tools/oracle/gen_ratconst.py`, `tools/oracle/gen_units.py`) to emit `package io.github.svijaykoushik.exact.*` / `import io.github.svijaykoushik.exact.*`; verify by inspecting the generated package lines in each script.
- [x] 3.2 Update `README.md`, `NOTICE`, `docs/reconnaissance-report.md`, `openspec/config.yaml`, and `openspec/specs/module-boundaries/spec.md` (`Purpose` line `Even Calc` → `Exact`) to reference `Exact` / `exact` / `io.github.svijaykoushik.exact` while preserving `"Calculator"` as the display name and `Even Design System` references; verify with `grep -rn -i -E "even[-_ ]?calc|com\.even\.calculator"` (excluding `openspec/changes/archive/` and `__pycache__`) returning zero matches.

## 4. GitHub Repository & Remote

- [x] 4.1 Rename the GitHub repository `svijaykoushik/even-calc` to `svijaykoushik/exact` via GitHub CLI/API and update local git `origin` remote URL to `git@github.com:svijaykoushik/exact.git`; verify with `git remote -v` and `git ls-remote origin HEAD`.
