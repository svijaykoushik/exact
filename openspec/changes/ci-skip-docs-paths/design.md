# Design

## Context

`.github/workflows/ci.yml` currently triggers `check-and-build` on every `push` to `main` and every `pull_request` targeting `main`, without any path filters. See `proposal.md` for motivation.

## Goals / Non-Goals

**Goals:**
- Prevent `.github/workflows/ci.yml` from running on `push` to `main` when all changed files are under `openspec/**`, `docs/**`, or `README.md`.
- Preserve CI execution when a `push` to `main` touches any other path (including mixed commits that touch both code/build files and docs).
- Preserve `pull_request` triggers on `main` without path filters.

**Non-Goals:**
- Modifying `.github/workflows/pages.yml` (already scoped via `paths`) or `.github/workflows/release.yml` (already tag-only).
- Adding path filters to `pull_request` triggers.

## Decisions

- **Use `paths-ignore` under `on.push` in `.github/workflows/ci.yml`**:
  Add:
  ```yaml
  on:
    push:
      branches: [main]
      paths-ignore:
        - "openspec/**"
        - "docs/**"
        - "README.md"
        - "**/README.md"
    pull_request:
      branches: [main]
  ```
  - *Rationale*: GitHub Actions evaluates `paths-ignore` natively at trigger time, so workflows are not even queued for matching commits. Including both `README.md` and `**/README.md` covers the root README and any module-level README files added later.
  - *Alternative considered*: Adding `paths-ignore` to `pull_request` as well. Rejected because if branch protection requires `check-and-build` on PRs, a skipped PR workflow leaves the required check permanently pending, whereas `push` to `main` has no such PR-merge gate.
  - *Alternative considered*: Job-level `if:` with `dorny/paths-filter`. Rejected as unnecessary external action overhead when GitHub Actions `paths-ignore` handles `push` filtering directly.

## Risks / Trade-offs

- **New root-level documentation files outside `docs/`** (e.g., `CONTRIBUTING.md`) → Not excluded by `docs/**` or `README.md`; can be added to `paths-ignore` later if introduced.
- **GitHub Actions trigger evaluation cannot be executed locally** → Validate YAML syntax locally and verify on the next docs/OpenSpec-only push to `main`.
