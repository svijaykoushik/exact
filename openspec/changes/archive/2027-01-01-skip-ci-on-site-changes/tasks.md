# Tasks

## 1. CI Workflow Trigger Filtering

- [x] 1.1 Update `.github/workflows/ci.yml` to add `"site/**"` to `on.push.paths-ignore` and add `paths-ignore` with `"site/**"` under `on.pull_request`, then verify valid YAML syntax and inspect `.github/workflows/ci.yml`, `.github/workflows/pages.yml`, and `.github/workflows/release.yml` to confirm only `Deploy GitHub Pages` triggers on `site/**`-only pushes to `main`.
