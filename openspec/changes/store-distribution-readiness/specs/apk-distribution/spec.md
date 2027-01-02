## ADDED Requirements

### Requirement: Omit Google dependency info block from release artifacts
The Android application build SHALL exclude AGP's encrypted `DependencyInfoBlock` from both release APKs and Android App Bundles (`includeInApk = false`, `includeInBundle = false`).

#### Scenario: Release APK contains no DependencyInfoBlock
- **WHEN** `:app:assembleRelease` produces a release APK
- **THEN** the APK signing block does not contain Google's `DependencyInfoBlock` (`0x504b4453` / `DependencyInfo`) and passes FOSS repository binary scanners (F-Droid / IzzyOnDroid)

### Requirement: Fastlane store metadata
The repository SHALL include `fastlane/metadata/android/en-US/` metadata containing the app title, short description (at most 80 characters), full description, store icon, phone screenshots, and release changelogs keyed by `versionCode`.

#### Scenario: Metadata present for current release versionCode
- **WHEN** a `v*` release tag is prepared
- **THEN** `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` exists for the tag's `versionCode` alongside `title.txt`, `short_description.txt`, `full_description.txt`, `images/icon.png`, and `images/phoneScreenshots/`
