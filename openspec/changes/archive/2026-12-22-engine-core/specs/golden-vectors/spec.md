# Spec Delta

## MODIFIED Requirements

### Requirement: Vector format
Each vector SHALL record an id, the calculator mode, the ordered command ids, the expected primary display, the expected expression display (or an explicit marker that it is not asserted), the expected error flag (or an explicit marker that it is not asserted), a source and a provenance. A file MAY declare one further column, defined in the callback counts requirement. Text SHALL be UTF-8 and compared exactly.

#### Scenario: Well-formed vector
- **WHEN** the validator reads a vector with every field present
- **THEN** it accepts it

#### Scenario: Missing field
- **WHEN** a vector lacks a required field
- **THEN** the validator rejects the file and names the vector id and the field

#### Scenario: Duplicate id
- **WHEN** two vectors in the vector set have the same id
- **THEN** the validator rejects the set

## ADDED Requirements

### Requirement: Callback counts column
A file MAY declare, in its column header, a final column holding the callback counts: how many times the maximum-digits, binary-operator, input-changed and no-right-parenthesis notifications fired since the start of the case, and the last parenthesis count. A file that declares it SHALL give it for every vector and it SHALL be compared exactly; a file that does not declare it asserts nothing about callbacks.

#### Scenario: Callback column declared
- **WHEN** a file declares the callback column and a vector lacks it
- **THEN** the validator rejects the file and names the vector id

#### Scenario: Existing files
- **WHEN** a file declares no callback column
- **THEN** it is accepted unchanged and callbacks are not compared

### Requirement: Engine vectors
The project SHALL keep generated engine vectors for standard, scientific and programmer modes, one vector per key prefix of each generated sequence, produced by a committed script from the Microsoft oracle, and every vector SHALL be replayed by `:calc-core:test` with exact comparison of the display text, expression text, error flag and callback counts.

#### Scenario: First divergence
- **WHEN** the Kotlin engine differs from the oracle on a keystroke sequence
- **THEN** the failure names the shortest failing prefix, so the first key that causes the difference is known

#### Scenario: Regeneration
- **WHEN** the engine vector generator runs twice against the same oracle
- **THEN** the files are byte-identical

### Requirement: Manager vectors are accounted for
Every case in `upstream-manager.tsv` and `oracle-generated.tsv` SHALL either be replayed through the Kotlin engine with exact comparison or be listed, with its id and a reason, in a committed excluded-vectors file; a case in neither place SHALL fail the build.

#### Scenario: Unaccounted case
- **WHEN** a case is added to the vector files and is neither replayed nor excluded
- **THEN** the accounting test fails and names the case
