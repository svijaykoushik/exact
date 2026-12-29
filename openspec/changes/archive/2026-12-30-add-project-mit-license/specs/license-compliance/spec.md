# Spec Delta

## ADDED Requirements

### Requirement: Project license text is included
The repository SHALL contain the full MIT License text and project copyright line (`Copyright (c) 2026 Vijaykoushik, S.`) in a root `LICENSE` file for Exact, separate from `LICENSE-MICROSOFT`.

#### Scenario: Project license verified
- **WHEN** the license verification task runs
- **THEN** it succeeds only if `LICENSE` exists at the repository root and contains the project copyright line and MIT permission text alongside `LICENSE-MICROSOFT` and `NOTICE`
