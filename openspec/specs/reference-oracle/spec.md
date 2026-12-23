# reference-oracle Specification

## Purpose

Provides a reproducible build of Microsoft's own calculation engine on Linux, so expected results for the Kotlin port come from the upstream code and not from reading it.

## Requirements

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

### Requirement: Oracle runs single Ratpack operations
The project SHALL provide an oracle mode that runs one Ratpack operation per request on operands given as raw representations (sign, exponent, limbs) after a stated sequence of context-configuration calls, and reports the raw result or the error code raised.

#### Scenario: Raw result
- **WHEN** an addition of two rationals is requested at radix 10 and precision 128
- **THEN** the oracle returns the result's sign, exponent and limbs for numerator and denominator

#### Scenario: Error code
- **WHEN** a division by zero is requested
- **THEN** the oracle returns the error code Microsoft raises, not a crash

### Requirement: Context history is reproducible
Because the Microsoft engine keeps configuration in process-wide state that depends on earlier configuration calls, every Ratpack request SHALL carry the full history of configuration calls that precede it, and the oracle SHALL run requests with different histories in separate processes.

#### Scenario: Different histories
- **WHEN** two requests have different configuration histories
- **THEN** they are executed in separate oracle processes, so neither sees the other's configuration

### Requirement: Oracle runs the Ratpack function layer
The Ratpack oracle mode SHALL also run exponential, logarithm, power, root, trigonometric, inverse trigonometric, hyperbolic, factorial, bitwise, shift, remainder and modulo operations, with the angle unit as an argument where the Microsoft function takes one, and report the raw result, the error code raised, or the absence of a result.

#### Scenario: Angle argument
- **WHEN** a sine is requested in gradians
- **THEN** the oracle applies the gradian scaling and returns the raw result

#### Scenario: Runaway input
- **WHEN** an operation does not finish within the generator's time limit
- **THEN** the generator stops and names the request instead of skipping it silently

### Requirement: Engine vector generation
The oracle workflow SHALL provide a committed script that generates engine vectors (random and curated keystroke sequences in all modes, expanded to one vector per prefix) from the built oracle, deterministically from a recorded seed, and the oracle check SHALL regenerate them and fail when the committed files differ.

#### Scenario: Deterministic seed
- **WHEN** the generator runs with the recorded seed
- **THEN** it produces the committed files byte for byte

#### Scenario: Oracle crash or hang
- **WHEN** the oracle fails or does not answer for a generated sequence
- **THEN** the generator stops and names the sequence instead of skipping it

### Requirement: Callback counts from the oracle
The manager oracle SHALL be able to report, in addition to the primary text, expression text and error flag, the callback counts defined by the vector format, without changing its output when that report is not requested.

#### Scenario: Default output unchanged
- **WHEN** the oracle runs without the callback report requested
- **THEN** its output is the three fields it has always produced and existing vectors regenerate identically

#### Scenario: Report requested
- **WHEN** the oracle runs with the callback report requested on `( 1 + 2 =` in scientific mode
- **THEN** the report includes the parenthesis count and the counts of the other notifications

### Requirement: Oracle runs manager operations
The oracle SHALL accept the manager operations of the vector format in a sequence, SHALL apply them to the upstream manager and SHALL print the manager state of the vector format after the sequence. Each case SHALL still run on a new manager.

#### Scenario: Memory case
- **WHEN** the sequence `1 MemorizeNumber CLEAR 2 MemorizeNumber MemorizedNumberLoad:1` is given
- **THEN** the oracle prints primary `1` and the memory strings `2` and `1`

### Requirement: Undefined upstream paths are not generated
The generators SHALL NOT produce sequences that make the upstream manager read past a list (memory operations on a missing item of a non-empty list) or use the engine's memory after the manager moved it out; each excluded class SHALL be listed with its reason.

#### Scenario: Excluded class
- **WHEN** the generator is run
- **THEN** no vector loads a memory item that is not in the list, and the exclusion list names that class

### Requirement: Oracle separators
The oracle driver SHALL accept `--decimal`, `--thousand` and `--grouping` and answer the engine's `sDecimal`, `sThousand` and `sGrouping` resources with them; without the options the answers are `.`, `,` and `3;0`, and the output for existing vector files is byte-identical.

#### Scenario: Comma decimal
- **WHEN** the oracle runs `1 . 5` with `--decimal ,`
- **THEN** the primary display is `1,5`
