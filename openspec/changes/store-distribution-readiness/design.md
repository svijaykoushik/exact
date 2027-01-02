# Design

## Context

See [proposal.md](proposal.md) for motivation. The repository already builds unauthenticated from Maven Central (`io.github.svijaykoushik:even-design-system:1.0.0`), has `signingConfig = null` when release keystore credentials are absent, and publishes a signed APK + SHA-256 on `v*` tags via `.github/workflows/release.yml`.

## Goals / Non-Goals

**Goals:**
- Make the `v0.1.1` release APK and git tag pass F-Droid and IzzyOnDroid inclusion checks.
- Provide complete English Fastlane metadata for both stores.
- Prepare the release on a dedicated `release/v0.1.1` branch with parallelizable implementation streams.

**Non-Goals:**
- Opening the external PR/issue on `fdroid/fdroiddata` or `IzzyOnDroid/izzyrepo` (those happen externally after `v0.1.1` is tagged).
- Changing `compileSdk` (`android-36.1`) or AGP (`9.1.1`) unless F-Droid's buildserver later requires it.
- Replacing `ic_github.xml` or modifying app UI.

## Decisions

1. **Disable `dependenciesInfo` in `app/build.gradle.kts`**
   - *Decision*: Add `dependenciesInfo { includeInApk = false; includeInBundle = false }` inside `android { ... }`.
   - *Rationale*: AGP embeds an encrypted `DependencyInfoBlock` in the APK signing block by default, which F-Droid and IzzyOnDroid scanners reject as an opaque non-free blob.
   - *Alternatives*: Stripping the block post-build in CI; rejected because F-Droid builds from source directly and expects Gradle not to emit it.

2. **Cut `v0.1.1` (`versionCode = 2`) instead of re-tagging `v0.1.0`**
   - *Decision*: Bump `versionCode = 2` and `versionName = "0.1.1"` and tag `v0.1.1`.
   - *Rationale*: `v0.1.0` is already tagged (`12125c1`) and published on GitHub Releases with `DependencyInfoBlock` present. Re-tagging breaks existing checksums and is discouraged by both repositories.

3. **Fastlane metadata under `fastlane/metadata/android/en-US/` (Copywriter + `research/`)**
   - *Decision*: Add `title.txt` ("Exact"), `short_description.txt`, `full_description.txt`, `changelogs/1.txt`, `changelogs/2.txt`, `images/icon.png` (512x512), and `images/phoneScreenshots/` reusing the 8 PNGs from `site/screenshots/`. A dedicated **Copywriter** subagent writes the text files sourced from `research/specs/fdroid-izzyondroid-aso.md`, `research/specs/01-product-positioning.md`, `research/specs/07-final-editorial-review.md`, and `research/reports/08-aso-copy-review.md`.
   - *Rationale*: Both F-Droid and IzzyOnDroid read this standard layout directly from the tagged commit, and `research/` already contains vetted positioning, ASO, and editorial copy rules. Using `Exact` as `title.txt` avoids colliding with generic "Calculator" store entries while keeping `strings.xml` `app_name` unchanged.

4. **Document `ic_github.xml` in `docs/third-party-icons.md`**
   - *Decision*: Add a short note in `docs/third-party-icons.md` identifying `ic_github.xml` as the GitHub Invertocat mark used solely to link to the project's GitHub repository.
   - *Rationale*: F-Droid reviewers audit drawable assets against attribution docs.

## Risks / Trade-offs

- **F-Droid buildserver support for `android-36.1` / AGP `9.1.1`** -> IzzyOnDroid mirrors the GitHub Release APK directly and is unaffected. For F-Droid, if `fdroidserver` / `sdkmanager` flags `android-36.1`, it can be addressed when opening the `fdroiddata` MR.
- **Reproducible builds with `androidx.profileinstaller` / `baseline-prof.txt`** -> Standard F-Droid-signed builds work out of the box (`signingConfig = null`). If F-Droid Reproducible Builds are opted into later, baseline profile determinism should be verified with `fdroid build`.
- **Outdated note in `openspec/config.yaml`** -> `openspec/config.yaml` still mentions `even-design-system` as a private package; noted for cleanup outside this change's runtime code if desired.
