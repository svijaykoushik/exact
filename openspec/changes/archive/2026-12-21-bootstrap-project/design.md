# Design

## Context

Greenfield repo. Facts verified from the Even Design System source (`svijaykoushik/even-design-system`, commit `ea5c919`, tag `v1.0.0`; CI publish run for the tag succeeded):

- Coordinates `com.even:even-design-system:<version>`, package `com.even.designsystem`, published to `https://maven.pkg.github.com/svijaykoushik/even-design-system`.
- Built with AGP 9.1.1, Gradle 9.3.1, Kotlin 2.2.10, Compose BOM 2026.06.01, JDK 17, minSdk 26, compileSdk 36 minor 1.
- Exposes (`api`) the Compose BOM, `ui`, `ui-graphics`, `material3` and `glance-appwidget` 1.1.1.
- Contents: `EvenTheme { }` composable (wraps `MaterialTheme`), `EvenTheme.colors` (`EvenColors`), `EvenTypography` (tabular numerals via `tnum`), light/dark color schemes, `WidgetThemeTokens`. **It contains tokens and theming only: no components** (no buttons, keypad, list items).
- Local machine: JDK 17, Android SDK at `~/Android/Sdk` with `android-36.1` and build-tools 36.0.0, no Gradle on PATH.
- The `svijaykoushik` `gh` login has `read:packages` (added 2026-12-21). The registry lists the private package `com.even.even-design-system`, and its 1.0.0 POM and AAR return a redirect to file storage when requested with that token, i.e. they exist and are readable. A Gradle resolution has not been run yet.

## Goals / Non-Goals

**Goals:**
- A reproducible multi-module build with mechanically enforced module boundaries.
- A proven path to resolve the design system, including a fallback when no PAT is available.
- License scaffolding in place before any Microsoft-derived code exists.

**Non-Goals:**
- Any calculation logic, golden-vector format, or oracle harness (next change).
- Real UI beyond a theme smoke screen and a licenses screen.
- CI configuration.

## Decisions

1. **Match the design system's toolchain exactly** (AGP 9.1.1, Gradle 9.3.1, Kotlin 2.2.10, Compose BOM 2026.06.01, JDK 17). It is the only combination known to work with the published artifact. Alternative: newer Kotlin/AGP; rejected until needed, since the AAR's compatibility with other versions is unverified. Versions live in one `gradle/libs.versions.toml`.
2. **Gradle wrapper copied from the design system repo** (Gradle 9.3.1) because no system Gradle exists. Same author and a verified version; the copied `gradle-wrapper.jar` checksum is verified against Gradle's published checksum for 9.3.1 during the task.
3. **Engine modules use the `org.jetbrains.kotlin.jvm` plugin with `jvmToolchain(17)`**, no Android plugin. Boundary enforcement is a Gradle task `verifyModuleBoundaries` (wired into `check`) that inspects each engine module's resolved `runtimeClasspath` and project dependencies and fails on `android*`, `androidx.*`, `com.google.android.*` or Compose groups, and on forbidden project edges. Alternative: convention only, no check; rejected since the requirement is mechanical and cheap to check.
4. **Design system repository block mirrors the DS README**, in `settings.gradle.kts`, with `repositoriesMode = FAIL_ON_PROJECT_REPOS` as the DS itself uses. Credentials come from `gpr.user`/`gpr.key` or `GITHUB_ACTOR`/`GITHUB_TOKEN`. The repository is declared with `content { includeGroup("com.even") }` so credentials are only sent for that group. The repo entry is added so the engine modules still configure and build without credentials; only `app` dependency resolution fails.
5. **Fallback without a PAT**: `publishToMavenLocal` from a checkout of the design system, then `mavenLocal()` scoped to group `com.even`. Documented in the README as a dev-only path; not committed as default.
6. **Use Material3 and `EvenTheme` as provided; calculator-specific widgets (keypad, display) are app-level code in later changes.** The design system has no components, so there is nothing to duplicate or reimplement. Any gap relative to Material3 is reported against the design system repo, not worked around silently.
7. **Glance arrives transitively.** The calculator does not use home-screen widgets, so it is dead weight in `app`. Option: exclude `androidx.glance` from the dependency (`exclude(group = "androidx.glance")`). Chosen only if resolution and compile still succeed (task verifies); otherwise keep and record. The cleaner long-term fix (making Glance a separate artifact) belongs in the design system repo.
   *Outcome (task 3.3):* the exclusion was applied. `assembleDebug` succeeds, no `androidx.glance` remains on the runtime classpath, and the APK shrinks from 13.4 MB to 11.4 MB. Bytecode inspection of the 1.0.0 AAR shows only `widget.WidgetThemeTokens` references Glance; `EvenTheme`, `EvenColors`, `ColorKt`, `TypeKt` and `ThemeKt` do not. Not run on a device (none attached). When release minification is enabled later, R8 may warn about the unused `WidgetThemeTokens`; add a `-dontwarn androidx.glance.**` rule then.
8. **License marker**: derived files include the line `// Derived from microsoft/calculator: <upstream path>` and the standard header (`// Copyright (c) Microsoft Corporation. All rights reserved.` / `// Licensed under the MIT License.`). `verifyLicenseHeaders` greps `src/` for the marker and requires the header. The upstream file path is mandatory so provenance stays traceable. The commit is recorded once in `NOTICE`.
9. **Licenses screen** renders `LICENSE-MICROSOFT` bundled as an app asset (copied by a Gradle task so the repository file stays the single source).
10. **Display name "Calculator"** is defined once as the string resource `app_name` and referenced from the manifest label and the on-screen title, so the two cannot drift and the name can be localised later. "Even Calc" stays the project/repository name (README, NOTICE). "Calculator" is a generic word; the earlier branding caution therefore means not reusing Microsoft's logo, icon or the name "Windows Calculator", and attribution in `NOTICE` and the licenses screen is unchanged. (A distinct Play Store listing name, if ever needed, is a separate concern.)

## Risks / Trade-offs

- [AGP 9.x / Gradle 9.x are new to the local environment; the Kotlin plugin integration under AGP 9 may differ from older guides] → Follow the DS build files verbatim and verify with a real build before layering anything.
- [Gradle resolution of the design system could still fail (e.g. credentials plumbing, POM/module metadata)] → Task 3.2 verifies resolution; fall back to decision 5 if it cannot be fixed.
- [`exclude` of Glance could break the DS at runtime if some theme code touches it] → Theme code was read and uses no Glance types; verified again by running the smoke screen on a device/emulator if available, else by compile only (and say so).
- [Boundary check relies on resolved classpath and misses source-level `import android.*` from the JDK-provided stubs] → Engine modules compile with no Android on the classpath, so such imports cannot compile.
- [Copied wrapper jar is a binary in the repo] → Checksum-verified; standard practice.
