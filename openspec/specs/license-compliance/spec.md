# license-compliance Specification

## Purpose

Ensures code derived from Microsoft Calculator carries Microsoft's copyright and MIT license notices and that those notices are shipped and verifiable, as the MIT license requires.

## Requirements

### Requirement: Microsoft license text is included
The repository SHALL contain the full MIT license text and copyright line of the Microsoft Calculator project in `LICENSE-MICROSOFT`, and a `NOTICE` file that identifies which modules contain derived code and the upstream repository and commit they were derived from.

#### Scenario: Notice files present
- **WHEN** the license verification task runs
- **THEN** it succeeds only if `LICENSE-MICROSOFT` contains the upstream copyright line and MIT permission text, and `NOTICE` references the upstream repository

### Requirement: Derived source files carry the notice
Every source file that is derived from Microsoft Calculator SHALL begin with a header stating the Microsoft copyright, the MIT license, and the upstream file or files it was derived from.

#### Scenario: Derived file without header
- **WHEN** a file contains the derived-code marker but lacks the Microsoft copyright and MIT header
- **THEN** the license verification task fails and lists the file

#### Scenario: Original file
- **WHEN** a file does not contain the derived-code marker
- **THEN** the license verification task does not require the Microsoft header

### Requirement: License shown in the app
The application SHALL make the Microsoft MIT notice available to users from within the app.

#### Scenario: Notice reachable
- **WHEN** a user opens the app's licenses information
- **THEN** the Microsoft copyright and MIT permission text are displayed

### Requirement: Project license text is included
The repository SHALL contain the full MIT License text and project copyright line (`Copyright (c) 2026 Vijaykoushik, S.`) in a root `LICENSE` file for Exact, separate from `LICENSE-MICROSOFT`.

#### Scenario: Project license verified
- **WHEN** the license verification task runs
- **THEN** it succeeds only if `LICENSE` exists at the repository root and contains the project copyright line and MIT permission text alongside `LICENSE-MICROSOFT` and `NOTICE`
