# Proposal

## Why

Changes to the landing page source in `site/` currently trigger the Android `CI` workflow (`./gradlew check :app:assembleDebug`) in addition to `Deploy GitHub Pages`, wasting CI minutes and delaying feedback on static site updates that do not affect the Android app or Gradle build.

## What Changes

- Exclude `site/**` from the `CI` workflow triggers on `main` (both `push` and `pull_request`), so changes confined to `site/` only trigger `Deploy GitHub Pages` (on `push` to `main`) and do not trigger `CI` or `Release APK`.
- Keep mixed changes (modifying `site/**` alongside app, library, or build files) triggering `CI` as before.

## Capabilities

### New Capabilities

### Modified Capabilities
- `apk-distribution`: Update `Automated verification and release publishing` so `CI` skips runs when a `push` or `pull_request` to `main` modifies only `site/**` (alongside existing exclusions on `push`).

## Impact

- `.github/workflows/ci.yml`: Add `site/**` to `on.push.paths-ignore` and add `paths-ignore` for `site/**` on `on.pull_request`.
- `.github/workflows/pages.yml` and `.github/workflows/release.yml`: Verified unchanged (`pages.yml` already scopes to `site/**` and `.github/workflows/pages.yml`; `release.yml` only triggers on `v*` tags).
