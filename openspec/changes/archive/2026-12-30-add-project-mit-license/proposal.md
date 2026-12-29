# Proposal

## Why

The repository currently has only `LICENSE-MICROSOFT` at its root, which causes GitHub and other tools to treat Microsoft's MIT license as the main license for the entire repository. Exact (`exact`) needs its own root `LICENSE` file covering original project code (UI, Android app, and non-ported modules) while preserving `LICENSE-MICROSOFT` and `NOTICE` for code derived from `microsoft/calculator`.

## What Changes

- Add a root `LICENSE` file for Exact under the MIT License (`Copyright (c) 2026 Vijaykoushik, S.`).
- Update `README.md` (`## Licenses`) to clarify that Exact is licensed under the MIT License in `LICENSE`, while derived code from Microsoft Calculator remains under Microsoft's copyright and MIT license in `LICENSE-MICROSOFT` and `NOTICE`.
- Extend the `verifyLicenseHeaders` Gradle task in `build.gradle.kts` to verify that root `LICENSE` exists and contains the project copyright and MIT permission text.
- Keep `LICENSE-MICROSOFT`, `NOTICE`, per-file derived headers, and the in-app third-party Microsoft notice (`LicenseNotice.kt`) unchanged.

## Capabilities

### New Capabilities

(none)

### Modified Capabilities

- `license-compliance`: Require the repository root to include Exact's own MIT `LICENSE` file and verify it in the license verification task alongside `LICENSE-MICROSOFT` and `NOTICE`.

## Impact

- Repository root: new `LICENSE`, updated `README.md`.
- Build verification: `verifyLicenseHeaders` in `build.gradle.kts`.
- Specs: `openspec/specs/license-compliance/spec.md` (delta spec).
