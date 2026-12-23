# Spec Delta

## Purpose

Provides a reproducible build of Microsoft's own calculation engine on Linux, so expected results for the Kotlin port come from the upstream code and not from reading it.

## ADDED Requirements

### Requirement: Oracle built from pinned unmodified upstream
The oracle SHALL be built from the upstream engine sources at the commit recorded in `NOTICE`, without editing any upstream file. Compatibility shims for the missing Windows headers SHALL live outside the upstream tree.

#### Scenario: Pinned commit
- **WHEN** the build script runs
- **THEN** it uses the upstream commit recorded in `NOTICE`, and it fails with a message naming both commits if the fetched tree is at a different commit

#### Scenario: Upstream files untouched
- **WHEN** the build finishes
- **THEN** the upstream source tree is byte-identical to the pinned commit

### Requirement: Oracle runs keystroke sequences
The oracle SHALL accept a sequence of upstream command ids per test case, starting from a reset engine in a stated calculator mode, and SHALL report the primary display, the expression display and whether the display is an error.

#### Scenario: Standard arithmetic
- **WHEN** the commands for `4 + 3 =` are run in standard mode
- **THEN** the primary display is `7` and the expression display is `4 + 3=`

#### Scenario: Non-terminating rational
- **WHEN** the commands for `1 ÷ 3 =` are run in standard mode
- **THEN** the primary display is `0.3333333333333333`

#### Scenario: Isolated cases
- **WHEN** two test cases run in one oracle process
- **THEN** the second case starts from a reset engine and is unaffected by the first

### Requirement: Oracle is validated against upstream expectations
The project SHALL provide a check that replays every extracted `CalculatorManagerTest` case through the oracle and compares the primary and expression display text exactly. A mismatch SHALL fail the check and list the case.

#### Scenario: All cases agree
- **WHEN** the check runs on the pinned commit
- **THEN** every extracted case matches exactly, or is listed in an explicit, justified exclusion list that the check prints

#### Scenario: Silent exclusion
- **WHEN** a case is skipped without an entry in the exclusion list
- **THEN** the check fails

### Requirement: Missing prerequisites are reported
The oracle build SHALL check for its prerequisites and report any that are missing by name before doing other work. It SHALL NOT be part of `./gradlew build`.

#### Scenario: No compiler
- **WHEN** the build script runs on a machine without a C++ compiler
- **THEN** it exits non-zero with a message naming the missing compiler

#### Scenario: Gradle build independent of the oracle
- **WHEN** `./gradlew build` runs on a machine without a C++ compiler
- **THEN** it does not need the oracle
