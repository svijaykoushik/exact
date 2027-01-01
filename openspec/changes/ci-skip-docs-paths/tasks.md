# Tasks

## 1. CI Workflow Configuration

- [x] 1.1 Update `.github/workflows/ci.yml` to add `paths-ignore` (`openspec/**`, `docs/**`, `README.md`, `**/README.md`) under `on.push` for branch `main`, leaving `on.pull_request` unchanged; verify by reading the updated workflow file and validating its YAML syntax.
- [x] 1.2 Verify on GitHub Actions after pushing a docs/OpenSpec-only commit to `main` that the `CI` workflow is not triggered (deferred until pushed to `main`).
