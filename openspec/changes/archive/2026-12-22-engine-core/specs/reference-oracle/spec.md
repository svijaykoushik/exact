# Spec Delta

## ADDED Requirements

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
