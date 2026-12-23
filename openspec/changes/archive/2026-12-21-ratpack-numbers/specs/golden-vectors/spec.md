# Spec Delta

## ADDED Requirements

### Requirement: Ratpack operation vectors
A second vector family SHALL record single Ratpack operations: an id, the configuration history, the operation name, the radix and precision, the operands, the expected result (a raw representation, an integer, a boolean or text) or the expected error code, and a provenance. Raw representations SHALL be written as sign, exponent and limbs in a fixed textual form that does not depend on any parser under test.

#### Scenario: Well-formed operation vector
- **WHEN** the validator reads an operation vector with every field present and a valid raw operand
- **THEN** it accepts it

#### Scenario: Malformed raw operand
- **WHEN** an operand has a limb that is not an unsigned 32-bit hex value, or a malformed sign or exponent
- **THEN** the validator rejects the file and names the vector id

### Requirement: Operation vectors are generated deterministically
Ratpack operation vectors SHALL be generated from a seeded pseudo-random generator plus a fixed list of boundary operands, and SHALL be reproducible byte for byte from the pinned upstream commit and the seed.

#### Scenario: Regeneration
- **WHEN** the generator runs twice with the same seed
- **THEN** the two outputs are identical

#### Scenario: Boundary operands
- **WHEN** vectors are generated
- **THEN** they include zero, one, negative values, single-limb and multi-limb numbers, values at the integer limits, and operands whose exponents are positive and negative
