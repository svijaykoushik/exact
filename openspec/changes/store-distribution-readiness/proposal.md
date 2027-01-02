# Proposal

## Why

Exact (`v0.1.0`) is ready for public FOSS distribution, but submitting to **F-Droid** and **IzzyOnDroid** currently has two blockers/gaps: AGP embeds Google's encrypted `DependencyInfoBlock` in the release APK by default (rejected by both repositories' scanners), and the repository lacks `fastlane/` metadata for store listings and changelogs. Because `v0.1.0` is already tagged and published, a `v0.1.1` release (`versionCode = 2`) is needed so both stores can ingest a clean, scanner-passing build.

## What Changes

- Disable AGP `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) in `app/build.gradle.kts` so release APKs contain no Google-encrypted `DependencyInfoBlock`.
- Add `fastlane/metadata/android/en-US/` store listing metadata (`title.txt`, `short_description.txt`, `full_description.txt`, `images/icon.png`, `images/phoneScreenshots/`, and `changelogs/` for `1` and `2`), with copies written by a Copywriter subagent using `research/` and the landing page (`site/index.html`) as reference, reusing screenshots from `site/screenshots/`.
- Bump `versionCode` to `2` and `versionName` to `"0.1.1"` in `app/build.gradle.kts` in preparation for tagging `v0.1.1`.
- Document the `ic_github.xml` trademarked icon in `docs/third-party-icons.md` for F-Droid licensing clarity.

## Capabilities

### New Capabilities
- None.

### Modified Capabilities
- `apk-distribution`: Add requirements for omitting `DependencyInfoBlock` from release APKs/bundles and maintaining Fastlane store metadata in the repository.

## Impact

- `app/build.gradle.kts`: `dependenciesInfo` block and version bump (`versionCode = 2`, `versionName = "0.1.1"`).
- `fastlane/metadata/android/en-US/**`: New directory with store text, icon, screenshots, and changelogs.
- `docs/third-party-icons.md`: Attribution/trademark note for `ic_github.xml`.
- `.github/workflows/release.yml`: Triggered on `v0.1.1` tag push (no workflow file changes required).
