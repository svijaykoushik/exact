# Tasks

## 1. Toolchain and wrapper

- [x] 1.1 Copy the Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/*`, Gradle 9.3.1) from the design system repo and verify the jar checksum against Gradle's published 9.3.1 wrapper checksum. Verify: `./gradlew --version` prints Gradle 9.3.1 on JDK 17.
- [x] 1.2 Create `gradle/libs.versions.toml` with AGP 9.1.1, Kotlin 2.2.10, Compose BOM 2026.06.01, JUnit 4.13.2 (versions from the design system catalog; add only what is used). Verify: `./gradlew help` succeeds.
- [x] 1.3 Create root `settings.gradle.kts` (plugin management as in the DS, `FAIL_ON_PROJECT_REPOS`, `google()`, `mavenCentral()`, GitHub Packages repo restricted to group `com.even` with credentials from `gpr.user`/`gpr.key` or `GITHUB_ACTOR`/`GITHUB_TOKEN`) and root `build.gradle.kts`; include the four modules. Verify: `./gradlew projects` lists all four.

## 2. Engine module skeletons

- [x] 2.1 Create `calc-core`, `calc-units`, `calc-dates` with the Kotlin JVM plugin, `jvmToolchain(17)`, JUnit, and one smoke test each. `calc-units`/`calc-dates` depend on `calc-core` via `implementation(project(":calc-core"))`. Verify: `./gradlew :calc-core:test :calc-units:test :calc-dates:test` passes without credentials and without the Android SDK variables set.
- [x] 2.2 Implement the `verifyModuleBoundaries` task (resolved classpaths and project edges; rules from the `module-boundaries` spec) and attach it to `check`. Verify: a temporary `androidx.core` dependency in `calc-core`, then a project dependency from `calc-core` to `calc-units`, each make the task fail with the module and artifact named; reverting makes it pass.

## 3. Android app skeleton and design system

- [x] 3.1 Create the `app` module: applicationId/namespace `com.even.calculator`, minSdk 26, compileSdk 36 minor 1 as in the DS, Compose enabled via `org.jetbrains.kotlin.plugin.compose`, `jvmToolchain(17)`, single `MainActivity` showing a composable inside `EvenTheme { }`. Verify: `./gradlew :app:assembleDebug` succeeds; the built manifest package is `com.even.calculator`.
- [x] 3.2 Declare `implementation("com.even:even-design-system:1.0.0")` in `app` only. Supply credentials without storing anything: `GITHUB_ACTOR=svijaykoushik GITHUB_TOKEN=$(gh auth token --user svijaykoushik)` (the login has `read:packages`); a PAT in `~/.gradle/gradle.properties` is only the alternative for machines without `gh`. Verify: `./gradlew :app:dependencies --configuration debugRuntimeClasspath` shows the artifact resolved from GitHub Packages. If resolution fails despite the package being present in the registry, report the cause and apply the `publishToMavenLocal` fallback from design decision 5, recording which path was used.
- [x] 3.3 Test the Glance exclusion (design decision 7): add `exclude(group = "androidx.glance")`, rebuild. Verify: `assembleDebug` still succeeds and `EvenTheme.colors` is referenced from the smoke composable; keep the exclusion only if so, and note the outcome in the design file's Decisions.
- [x] 3.4 Verify missing-credentials behavior. Verify: with `gpr.*` unset and no `GITHUB_*` env, `./gradlew :calc-core:test` still passes and `:app:assembleDebug` fails with a message that names the missing credentials (add a clear `GradleException` message if Gradle's default is not clear).
- [x] 3.5 Add a JVM unit test in `app` that asserts `EvenLightColorScheme.primary == SageLight` or a similar token read, proving the dependency is on the unit-test classpath. Verify: `./gradlew :app:testDebugUnitTest` passes.
- [x] 3.6 Set the display name to "Calculator": add `app/src/main/res/values/strings.xml` with `app_name`, reference it from the manifest label and the `MainActivity` title (no hardcoded name), and update the stale "Even Calc" app-name mention in `docs/reconnaissance-report.md`. Verify: `aapt2 dump badging` on the built APK shows `application-label:'Calculator'`, `grep -rn "Even Calc" app/src` finds nothing, and `./gradlew :app:testDebugUnitTest :app:assembleDebug` passes.

## 4. License scaffolding

- [x] 4.1 Add `LICENSE-MICROSOFT` with the upstream `LICENSE` text copied verbatim from `microsoft/calculator` at `e6b8a4e94b5a3e8c29d82372366b72fbf4bfdb5c`, and `NOTICE` naming the upstream repo, that commit, and the derived modules (`calc-core`, `calc-units`, `calc-dates`). Verify: `diff` of the license text against the upstream file is empty.
- [x] 4.2 Add the derived-file header template to `docs/` and implement `verifyLicenseHeaders` (marker `// Derived from microsoft/calculator:`; required header lines per design decision 8) attached to `check`. Verify: a temporary file with the marker but no header fails with its path listed; with the header it passes; a file without the marker is ignored.
- [x] 4.3 Bundle `LICENSE-MICROSOFT` as an app asset through a Gradle copy task and show it on a minimal licenses screen reachable from `MainActivity`. Verify: a Compose or ViewModel unit test confirms the displayed text contains "Copyright (c) Microsoft Corporation" and "Permission is hereby granted"; manually confirm on a device if one is available, otherwise state that it was not run on-device.

## 5. Shared test data and docs

- [x] 5.1 Create `testdata/README.md` stating that golden-vector format is defined by the next change (`test-oracle-and-vectors`), and add a root `README.md` with the build prerequisites (JDK 17, Android SDK 36.1, PAT setup, fallback). Verify: a fresh clone follows the README to a green `./gradlew build`, or the README is corrected where it does not.
- [x] 5.2 Update `docs/reconnaissance-report.md` sections 0 and 6 with the verified design-system facts (tokens and theming only, no components; coordinates; toolchain constraints; auth). Verify: no statement in section 6 remains marked unverified without a reason.

## 6. Final verification

- [x] 6.1 Run `./gradlew clean build` with credentials set. Verify: it passes, including `verifyModuleBoundaries` and `verifyLicenseHeaders`, and run `openspec validate bootstrap-project --strict`.
