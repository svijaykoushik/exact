# Tasks

## 1. Root License & Documentation

- [x] 1.1 Create root `LICENSE` with the MIT License text and `Copyright (c) 2026 Vijaykoushik, S.` for Exact, and verify `LICENSE-MICROSOFT` and `NOTICE` remain unchanged
- [x] 1.2 Update the `## Licenses` section in `README.md` to document both Exact's root `LICENSE` and Microsoft's `LICENSE-MICROSOFT` / `NOTICE`, and verify the referenced paths exist

## 2. Build Verification

- [x] 2.1 Extend `verifyLicenseHeaders` in `build.gradle.kts` to require root `LICENSE` with the project copyright line (`Copyright (c) 2026 Vijaykoushik, S.`) and MIT permission text (`Permission is hereby granted, free of charge`), and verify `./gradlew verifyLicenseHeaders` passes
- [x] 2.2 Run `./gradlew check` (or note any environment-gated tasks) to verify license verification and existing tests pass together (root `:check` + `:calc-core:check :calc-units:check :calc-dates:check` passed; `:app:check` gated on `GITHUB_ACTOR`/`GITHUB_TOKEN` at `:app:checkGithubPackagesCredentials`)
