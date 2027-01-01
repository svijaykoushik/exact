# Tasks

## 1. Maven Central Migration & Public Repo Hygiene

- [x] 1.1 Update `gradle/libs.versions.toml`, `settings.gradle.kts`, and `app/build.gradle.kts` to resolve `io.github.svijaykoushik:even-design-system:1.0.0` from Maven Central (removing `maven.pkg.github.com` and `checkGithubPackagesCredentials`), update any changed imports if needed, and verify `./gradlew check :app:assembleDebug` succeeds with no `GITHUB_ACTOR`/`GITHUB_TOKEN` set
- [x] 1.2 Update `README.md` to remove GitHub Packages / `read:packages` prerequisites and verify the documented build and test commands match working Gradle tasks
- [x] 1.3 Verify the Tabler Icons copyright line in `docs/third-party-icons.md` against the upstream Tabler Icons `LICENSE` and remove the pre-release reminder

## 2. Release Signing & R8 Verification

- [x] 2.1 Generate a dedicated release keystore (`exact-release.jks`) locally with `keytool`, back up the keystore and credentials outside the repository, and verify `keytool -list -v` confirms the key alias and certificate
- [x] 2.2 Configure `signingConfigs` in `app/build.gradle.kts` so `release` reads keystore path/alias/passwords from environment variables or Gradle properties (moving debug-signed benchmarking to a separate build type or opt-in) and verify `./gradlew :app:assembleRelease` signs with the release key when credentials are provided
- [x] 2.3 Install and smoke-test the R8-minified, release-signed APK (`v0.1.0`, `versionCode = 1`) on a device (launch, Standard/Scientific/Programmer/Unit Converter modes, key sounds, licenses screen) and add any required keep rules to `app/proguard-rules.pro`
- [x] 2.4 Triage deferred checks in `docs/roadmap.md` (`BrandingRenderTest`, launcher icon & cold-start splash check, converter light/landscape/TalkBack) and update `docs/roadmap.md` with what was verified for `v0.1.0`

## 3. CI & GitHub Releases Pipeline

- [x] 3.1 Add `.github/workflows/ci.yml` to run `./gradlew check :app:assembleDebug` on pull requests and pushes to `main`, and verify the workflow syntax and a green run on GitHub Actions
- [x] 3.2 Add release signing secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`) in repository settings and add `.github/workflows/release.yml` triggered on `v*` tags to run `./gradlew check`, build `:app:assembleRelease`, generate `exact-release.apk` and `exact-release.apk.sha256`, and publish the GitHub Release

## 4. GitHub Pages Static Landing Site

- [x] 4.1 Capture real device screenshots (Standard Light/Dark, Scientific with `Trigonometry ▾` flyout, Programmer `Beta` in `WORD`/`BYTE` Dark, Unit Converter Light/Dark) per `research/specs/04-visual-communication.md` after task 2.4 checks pass
- [x] 4.2 Build the static HTML/CSS/vanilla-JS product landing page in `site/` (`index.html`, `styles.css`, `script.js`, screenshots) with overlapping hero phones, minimal architectural CSS device bezels, borderless mode-panel layout with display-scale typography (`max-width: 32ch` measure, `235px` phone scale, unchanged copy), outcome-focused mode copy, direct `releases/latest/download/exact-release.apk` CTA, and quiet footer links (`LICENSE`, `NOTICE`, GitHub), and verify layout, mode/theme tabs, and links locally in a browser
- [x] 4.3 Add `.github/workflows/pages.yml` using `actions/configure-pages`, `actions/upload-pages-artifact`, and `actions/deploy-pages` for `site/`, enable GitHub Pages in repository settings, and verify the live `https://svijaykoushik.github.io/exact/` site loads and links resolve
- [x] 4.4 Add SEO-positioned `<title>`/`<meta name="description">`, canonical URL, `theme-color`, Open Graph, and Twitter Card metadata to `site/index.html`, push to `main`, and verify the live HTML
- [x] 4.5 Generate a `1200×630` `site/og-image.png` social card (Exact logo, headline, and `Download APK` CTA), update `site/index.html` (`summary_large_image`, `<= 125`-char description, `og-image.png` with `1200×630` dimensions), push to `main`, and verify the live HTML and image dimensions
- [x] 4.6 Generate `site/apple-touch-icon.png` (`180×180` from `site/favicon.svg`), add `site/site.webmanifest`, add `og:locale` (`en_US`), `twitter:site` (`@VijaykoushikS`), and JSON-LD `SoftwareApplication` structured data to `site/index.html`, push to `main`, and verify live on `https://svijaykoushik.github.io/exact/`

## 5. Public Launch & v0.1.0 Tag

- [x] 5.1 Switch `svijaykoushik/exact` repository visibility to public on GitHub and verify the repo, README, and GitHub Pages site are publicly accessible without authentication
- [x] 5.2 Push tag `v0.1.0` and verify the release workflow publishes the signed `exact-release.apk` and `.sha256` assets on GitHub Releases and the landing page download link succeeds
