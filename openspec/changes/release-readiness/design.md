# Design

## Context

See `proposal.md` for motivation. Key starting constraints observed in the repo:
- `gradle/libs.versions.toml` and `settings.gradle.kts` currently fetch `com.even:even-design-system:1.0.0` from `https://maven.pkg.github.com/svijaykoushik/even-design-system` with `checkGithubPackagesCredentials` in `app/build.gradle.kts`.
- `app/build.gradle.kts` currently sets `versionCode = 1`, `versionName = "0.1.0"`, enables R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) with an empty `app/proguard-rules.pro`, and falls back to `signingConfigs.getByName("debug")` on `release`.
- `app/src/main/res/values/strings.xml` intentionally sets `app_name` to `"Calculator"` for launcher muscle memory.
- No `.github/workflows/` or GitHub Pages site exist yet.

## Goals / Non-Goals

**Goals:**
- Enable unauthenticated builds of `:app` using `io.github.svijaykoushik:even-design-system:1.0.0` from Maven Central (exact package/import compatibility to be verified during implementation).
- Separate release signing from debug/benchmark signing using a dedicated per-app keystore stored outside the repo and injected via CI secrets / local env vars.
- Automate CI checks (`./gradlew check`) and `v0.1.0` GitHub Release APK + `.sha256` publishing.
- Ship a minimal static HTML/CSS site in `site/` deployed via GitHub Actions `actions/deploy-pages`.

**Non-Goals:**
- Google Play Store (`.aab` / Play App Signing) publishing.
- Automated in-app self-updater or update-check network permission (the app remains completely offline with only `VIBRATE`).
- Completing feature-level roadmap items (`date-calculations`, `currency-conversion`, `units-whimsical-and-suggestions`) before `v0.1.0`.

## Decisions

1. **Maven Central dependency migration**
   - Update `gradle/libs.versions.toml` to `group = "io.github.svijaykoushik", name = "even-design-system", version.ref = "evenDesignSystem"` (`1.0.0`).
   - Remove the `maven.pkg.github.com` repository block from `settings.gradle.kts` and `checkGithubPackagesCredentials` from `app/build.gradle.kts`.
   - *Alternative*: Keep GitHub Packages with a CI PAT. Rejected because Maven Central removes all auth friction for contributors and CI.

2. **Dedicated per-app keystore & signing config**
   - Generate one dedicated `.jks` keystore for Exact locally (`keytool`) and store base64 keystore + passwords + alias as GitHub Actions secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`).
   - In `app/build.gradle.kts`, configure `signingConfigs.create("release")` reading `RELEASE_STORE_FILE` / env vars, and keep debug-signed release benchmarking in a separate `benchmark` build type (or explicit opt-in) so `release` never silently ships debug-signed.
   - *Alternative*: Share one keystore across all apps. Rejected to isolate blast radius if a repo secret is ever exposed.

3. **Stable APK asset naming for `releases/latest/download/`**
   - Publish a stable filename (e.g., `exact-release.apk` and `exact-release.apk.sha256`, or `exact-v0.1.0.apk` alongside a stable link) on GitHub Releases. Using `exact-release.apk` lets the static landing page link directly to `https://github.com/svijaykoushik/exact/releases/latest/download/exact-release.apk` without requiring client-side JS API calls (though optional progressive enhancement can display the tag version).
   - *Alternative*: Versioned-only filename requiring GitHub REST API fetch on every page load. Rejected as fragile under API rate limits.

4. **Static HTML/CSS landing site in `site/`**
   - Place plain `index.html`, `styles.css`, minimal vanilla JS (for the 4-mode + Light/Dark screenshot switcher), and device screenshots in `site/` and deploy via GitHub Actions (`actions/configure-pages`, `actions/upload-pages-artifact`, `actions/deploy-pages`) instead of Jekyll or a JS bundler.
   - Structure as a product-focused page using the brand palette:
     1. Hero with overlapping Light/Dark Standard screenshots (no captions), direct value statement, and primary GitHub Release APK CTA.
     2. Interactive 4-mode tabbed switcher (`Standard`, `Scientific`, `Programmer [Beta]`, `Unit converter`) with Light/Dark toggle and outcome-focused copy; no `Coming soon` modes or QA caveats.
     3. Behavioral highlights (decimal accuracy, zero-dead-zone touch + haptics, regional formatting + in-session history/memory).
     4. Direct closing CTA (`Just math. No ads.`) and a minimal footer carrying source, `LICENSE`, `NOTICE`, and privacy links.
   - Visual framing & mode-section typography (preserving existing copy):
     - Frame screenshots in minimal architectural CSS phone bezels (thin `#1f1a16` / `#2a221c` frame, ~`28px` outer radius, ~`21px` inner screen radius, subtle inner hairline, and a tiny punch-hole camera dot) so full-bleed Android captures (including status and nav bars) read cleanly against `#f6f2e9`.
     - Include `site/favicon.svg` and `site/apple-touch-icon.png` (`180×180`) sourced from the Android launcher icon assets (`ic_launcher_foreground.xml`, `ic_launcher.xml`, `colors_brand.xml`), `site/site.webmanifest`, a `1200×630` `site/og-image.png` social preview card (app logo, headline, mode summary, and `Download APK` CTA), SEO-positioned `<title>`/`<meta name="description">` (`<= 125` chars), canonical URL, `theme-color`, Open Graph (`og:locale` `en_US`, `1200×630`), `summary_large_image` Twitter Card (`twitter:site` `@VijaykoushikS`), and JSON-LD `SoftwareApplication` structured data in `site/index.html`.
     - Remove the outer `.mode-panel` card border/background and scale `.phone-frame.single` to `max-width: 235px` (`1fr 0.85fr` grid) so the text column sits on the page background with display-scale `h3` (`clamp(1.85rem, 3vw, 2.5rem)` with a `24px` `#bc5e45` accent rule) and a tighter editorial `<p>` measure (`max-width: 32ch`, `clamp(1.06rem, 1.4vw, 1.25rem)`).
   - *Alternative*: `docs/` folder on `main`. `docs/` already holds project markdown docs (`reconnaissance-report.md`, `roadmap.md`, etc.), so `site/` keeps web assets cleanly separated.

5. **Initial release version `0.1.0`**
   - Keep `versionCode = 1`, `versionName = "0.1.0"`, matching the current Beta / Coming-soon drawer badges and unbuilt roadmap modes, with a seamless in-place upgrade path to `1.0.0` (`versionCode = 2`) later.

## Risks / Trade-offs

- **Unverified Maven Central artifact & imports** → `io.github.svijaykoushik:even-design-system:1.0.0` coordinates were provided out-of-band and have not yet been resolved in this repo; if the library's internal Kotlin package changed from `com.even...`, imports in `app/` will need updating when running `:app:compileDebugKotlin`.
- **R8 minification with empty `proguard-rules.pro`** → `isMinifyEnabled = true` may strip or break runtime behavior if anything relies on reflection or missing keep rules. Mitigation: assemble and smoke-test the signed/minified release APK on a device before tagging `v0.1.0`.
- **Keystore loss** → Losing the `.jks` or credentials prevents in-place APK updates for existing users. Mitigation: back up `.jks` and passwords in an encrypted password manager before adding CI secrets.
- **Unverified deferred checks in `docs/roadmap.md`** → `app-branding` and `units-converter` still list deferred on-device checks (safe zone render test, light/landscape converter, TalkBack). Mitigation: triage and run/accept them explicitly before tagging `v0.1.0`.
