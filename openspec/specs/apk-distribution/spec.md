# apk-distribution Specification

## Purpose

TBD

## Requirements

### Requirement: Unauthenticated app build
The application build SHALL resolve `io.github.svijaykoushik:even-design-system:1.0.0` from Maven Central without requiring GitHub Packages credentials or environment variables.

#### Scenario: Clean build without credentials
- **WHEN** a contributor or CI runner with no GitHub Packages credentials runs `./gradlew check` or `./gradlew :app:assembleDebug`
- **THEN** Gradle resolves `even-design-system` from Maven Central and completes without prompting for `GITHUB_ACTOR`, `GITHUB_TOKEN`, `gpr.user`, or `gpr.key`

### Requirement: Release APK signing
The `release` build type SHALL sign APKs with a dedicated release keystore supplied via environment variables or Gradle properties outside version control, and SHALL NOT silently ship a debug-signed release APK.

#### Scenario: Release build with signing credentials
- **WHEN** release keystore path, store password, key alias, and key password are provided at build time
- **THEN** `:app:assembleRelease` produces an APK signed with the release key

#### Scenario: Local benchmark or debug build without release keystore
- **WHEN** a developer builds a local debug or benchmark APK without release keystore credentials
- **THEN** the build succeeds using debug signing without altering the `release` signing requirement

### Requirement: Automated verification and release publishing
The repository SHALL run automated checks on pull requests to `main` and on pushes to `main` that modify files outside `openspec/**`, `docs/**`, `site/**`, and `README.md` (and SHALL skip `CI` on `pull_request` to `main` when only `site/**` is modified), and SHALL publish a signed APK and its SHA-256 checksum on GitHub Releases when a version tag (`v*`) is pushed.

#### Scenario: Docs-only push to main skips CI
- **WHEN** a push to `main` modifies only files matching `openspec/**`, `docs/**`, or `README.md`
- **THEN** the CI workflow does not run

#### Scenario: Site-only push to main skips CI and triggers Pages
- **WHEN** a push to `main` modifies only files matching `site/**`
- **THEN** the CI workflow does not run and the Deploy GitHub Pages workflow deploys `site/`

#### Scenario: Site-only pull request to main skips CI
- **WHEN** a pull request targeting `main` modifies only files matching `site/**`
- **THEN** the CI workflow does not run

#### Scenario: Mixed push to main runs CI
- **WHEN** a push to `main` modifies at least one file outside `openspec/**`, `docs/**`, `site/**`, and `README.md` (even alongside excluded files)
- **THEN** the CI workflow runs `./gradlew check :app:assembleDebug`

#### Scenario: Tag-triggered release
- **WHEN** a `v*` tag (such as `v0.1.0`) matching the app version is pushed
- **THEN** the release workflow runs `./gradlew check`, builds the signed release APK, computes its SHA-256 checksum, and creates a GitHub Release with the APK and checksum attached

### Requirement: Pre-public attribution accuracy
All third-party attribution notices SHALL accurately reflect upstream license texts before public release.

#### Scenario: Tabler Icons attribution verified
- **WHEN** `docs/third-party-icons.md` is reviewed prior to release
- **THEN** the Tabler Icons copyright line matches the upstream Tabler Icons `LICENSE` with no unresolved verification notes
