## MODIFIED Requirements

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
