# Proposal

## Why

Exact (`io.github.svijaykoushik.exact`) is ready to transition from a private development repository to a public release at `v0.1.0` (`versionCode = 1`). Currently, `:app` depends on a private GitHub Packages coordinate for `even-design-system`, `release` builds fall back to debug signing, no CI/release workflows exist, and there is no public landing site for direct APK distribution.

## What Changes

- Switch `even-design-system` from the private GitHub Packages repository (`com.even:even-design-system:1.0.0`) to Maven Central (`io.github.svijaykoushik:even-design-system:1.0.0`), removing `maven.pkg.github.com`, `checkGithubPackagesCredentials`, and credential prerequisites from Gradle and `README.md`.
- Configure dedicated release APK signing via environment variables / Gradle properties in `app/build.gradle.kts` (keeping debug signing only for local/benchmark builds) and verify the R8-minified `release` APK (`app/proguard-rules.pro` is currently empty).
- Add GitHub Actions workflows for continuous verification (`./gradlew check` and build) and tag-triggered (`v*`) GitHub Releases publishing the signed `v0.1.0` APK and its SHA-256 checksum.
- Add a static HTML/CSS landing site deployed to GitHub Pages via GitHub Actions, linking to the latest GitHub Release APK, SHA-256 verification instructions, license/privacy details, and the `"Calculator"` launcher-name note.
- Complete pre-public attribution and release hygiene checks (verifying the Tabler Icons copyright line in `docs/third-party-icons.md` against Tabler's `LICENSE`, and triaging deferred checks in `docs/roadmap.md`).

## Capabilities

### New Capabilities
- `apk-distribution`: Release signing configuration, unauthenticated Maven Central dependency resolution, CI verification, and tag-triggered GitHub Releases APK + SHA-256 publishing.
- `landing-site`: Static GitHub Pages site and deployment workflow providing direct APK download, checksum verification guidance, and project/privacy overview.

### Modified Capabilities
<!-- None; existing app-shell, app-branding, and license-compliance requirements remain unchanged. -->

## Impact

- `gradle/libs.versions.toml`, `settings.gradle.kts`, `app/build.gradle.kts`, `app/proguard-rules.pro`
- `README.md`, `docs/third-party-icons.md`, `docs/roadmap.md`
- `.github/workflows/` (CI check, release APK publishing, GitHub Pages deployment)
- `site/` (static HTML/CSS/assets for GitHub Pages)
- Repository settings (GitHub Actions release signing secrets, GitHub Pages source, public visibility)
