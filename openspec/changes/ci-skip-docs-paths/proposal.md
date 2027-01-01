# Proposal

## Why

Pushes to `main` that only update OpenSpec artifacts (`openspec/**`), project documentation (`docs/**`), or `README.md` currently trigger the full Gradle CI workflow (`.github/workflows/ci.yml`), wasting runner minutes and delaying feedback on non-code commits.

## What Changes

- Update `.github/workflows/ci.yml` so `push` events to `main` ignore changes confined to `openspec/**`, `docs/**`, and `README.md`.
- Keep `pull_request` triggers on `main` unchanged so PR status checks continue to run if branch protection requires them.
- Refine the `apk-distribution` requirement for automated verification to reflect the `push` path exclusions on `main`.

## Capabilities

### New Capabilities

_(none)_

### Modified Capabilities

- `apk-distribution`: Refine the `Automated verification and release publishing` requirement so `push` events to `main` that only modify `openspec/**`, `docs/**`, or `README.md` do not trigger the CI workflow.

## Impact

- `.github/workflows/ci.yml` (workflow trigger configuration)
- `openspec/specs/apk-distribution/spec.md` (via delta spec)
