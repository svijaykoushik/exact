# Design

## Context

See [proposal.md](proposal.md) for motivation and scope. Currently:
- The Gradle root project is `even-calc` (`settings.gradle.kts`), and the GitHub repository is `svijaykoushik/even-calc`.
- The Android `namespace`, `applicationId`, and all Kotlin source/test packages across `app`, `calc-core`, `calc-units`, and `calc-dates` use `com.even.calculator`.
- Root `build.gradle.kts` hardcodes `com/even/calculator` in `derivedPackages` and `derivedFiles` (used by `verifyLicenseHeaders`) and `com\.even\.calculator` in `verifyAppBoundary`.
- Code generators in `tools/app/gen_keytable.py` and `tools/oracle/gen_*.py` emit `package com.even.calculator.*`.
- Documentation (`README.md`, `NOTICE`, `calc-core/README.md`, `calc-units/README.md`, `docs/reconnaissance-report.md`) and `openspec/config.yaml` reference `Even Calc`, `even-calc`, and `com.even.calculator`.
- The user-facing display name is `"Calculator"` (`app/src/main/res/values/strings.xml`), and the UI depends on the separate private package `com.even:even-design-system` (`svijaykoushik/even-design-system`).

## Goals / Non-Goals

**Goals:**
- Move all Kotlin/Java packages and directory trees from `com/even/calculator` to `io/github/svijaykoushik/exact` while preserving git history (via `git mv` or equivalent) and keeping all Microsoft copyright/MIT headers intact for `verifyLicenseHeaders`.
- Update Gradle build configuration, verification tasks, code generators, OpenSpec config/specs, and project documentation to `Exact` / `exact` / `io.github.svijaykoushik.exact`.
- Rename the GitHub repository `svijaykoushik/even-calc` to `svijaykoushik/exact` and update the local git `origin` remote URL.

**Non-Goals:**
- Changing the user-facing display name (`"Calculator"` in `strings.xml` and UI strings).
- Renaming or modifying the external `Even Design System` dependency (`com.even:even-design-system`, `svijaykoushik/even-design-system`, `com.even.designsystem.*`, `EvenTheme`).
- Renaming the local workspace directory on disk (`even-calc/`), which is outside git-tracked files.
- Rewriting historical OpenSpec archive entries under `openspec/changes/archive/`.

## Decisions

1. **Package structure: `io.github.svijaykoushik.exact.<module>`**
   - Keep the existing subpackage layout (`calccore.*`, `calcunits.*`, `calcdates.*`, and `app`'s `design`, `shell`, `standard`, `scientific`, `programmer`, `units`, `haptics`, `sounds`) directly under `io.github.svijaykoushik.exact` (e.g., `io.github.svijaykoushik.exact.calccore.engine`).
   - *Alternative*: `com.exact.calccore` without `.app` for library modules. Rejected because the user specified `io.github.svijaykoushik.exact` as the project package, and keeping one consistent root prefix avoids split package roots and simplifies search/replace and boundary rules.

2. **Directory relocation before or with package/import rewrites**
   - Move each module's `src/{main,test,androidTest}/{kotlin,java}/com/even/calculator` directory tree to `.../io/github/svijaykoushik/exact` (removing empty `com/even` parent directories) and update `package` / `import` / KDoc references in all `.kt` and `.java` files.
   - Update `build.gradle.kts` (`derivedPackages`, `derivedFiles`, `verifyAppBoundary`) in the same step so `./gradlew check` (`verifyLicenseHeaders`, `verifyAppBoundary`, `verifyModuleBoundaries`) stays green.

3. **GitHub repository rename & local remote update**
   - Rename `svijaykoushik/even-calc` → `exact` using GitHub CLI (`gh repo rename exact --repo svijaykoushik/even-calc --yes` or GitHub REST API) during apply, then update `git remote set-url origin git@github.com:svijaykoushik/exact.git`.
   - *Fallback*: If GitHub auth lacks `repo` admin scope or network access is unavailable during apply, report the exact command/API call needed as a blocked/deferred step rather than faking completion.

4. **Historical documents (`docs/reconnaissance-report.md`)**
   - Update the title/references to `Exact` / `exact` while preserving the historical decision note context (noting the rename from the working name `Even Calc` to `Exact`).

## Risks / Trade-offs

- **Broken `verifyLicenseHeaders` if `derivedPackages` / `derivedFiles` paths are missed** → Update `build.gradle.kts` alongside the directory move and run `./gradlew verifyLicenseHeaders verifyAppBoundary verifyModuleBoundaries`.
- **Broken code generators if `tools/` scripts are missed** → Update all generator scripts under `tools/` (`gen_keytable.py`, `gen_commandsk.py`, `gen_enginestrings.py`, `gen_ratconst.py`, `gen_units.py`) and verify no `com.even.calculator` remains outside `openspec/changes/archive/`.
- **Existing device install collision (`com.even.calculator` vs `io.github.svijaykoushik.exact`)** → Existing debug APKs under `com.even.calculator` remain separate on-device until uninstalled; update `README.md` and `openspec/config.yaml` MIUI `appops` instructions to `io.github.svijaykoushik.exact`.
