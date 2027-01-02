# Tasks

## 1. Branch Setup

- [x] 1.1 Create and check out release branch `release/v0.1.1` from `main` and verify `git branch --show-current` outputs `release/v0.1.1`

## 2. Parallel Workstreams (after 1.1; run concurrently with subagents)

### Stream A: Gradle Build & Versioning (`app/build.gradle.kts`)

- [x] 2.1 Disable `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) and bump `versionCode` to `2` and `versionName` to `"0.1.1"` in `app/build.gradle.kts`, verifying `:app:assembleRelease` succeeds

### Stream B: Fastlane Copy & Assets (Copywriter subagent + `research/`)

- [x] 2.2 Invoke a Copywriter subagent to read `research/specs/fdroid-izzyondroid-aso.md`, `research/specs/01-product-positioning.md`, `research/specs/07-final-editorial-review.md`, and `research/reports/08-aso-copy-review.md` and write `fastlane/metadata/android/en-US/title.txt` (`Exact`), `short_description.txt` (<= 80 chars), `full_description.txt`, `changelogs/1.txt`, and `changelogs/2.txt`, verifying character limits and UTF-8 encoding
- [x] 2.3 Add `fastlane/metadata/android/en-US/images/icon.png` (512x512) and copy the PNGs from `site/screenshots/` into `fastlane/metadata/android/en-US/images/phoneScreenshots/`, verifying all image dimensions and formats

### Stream C: Attribution Docs (`docs/third-party-icons.md`)

- [x] 2.4 Document `ic_github.xml` in `docs/third-party-icons.md` as the GitHub Invertocat mark used solely to link to the repository

## 3. Integration & Release Verification (after Streams A–C)

- [x] 3.1 Run `./gradlew check :app:assembleRelease` cleanly without GitHub Packages credentials and verify all checks pass and the release APK contains no `DependencyInfoBlock`

## Workflow follow-up

- Merge `release/v0.1.1` into `main` and tag `v0.1.1` so `.github/workflows/release.yml` publishes the signed APK and SHA-256 checksum.
- Open the IzzyOnDroid inclusion issue (`IzzyOnDroid/izzyrepo`) and F-Droid MR (`fdroid/fdroiddata`) referencing `v0.1.1`.
- Archive this change after `v0.1.1` is released.
