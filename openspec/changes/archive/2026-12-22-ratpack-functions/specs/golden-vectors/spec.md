# Spec Delta

## ADDED Requirements

### Requirement: Ratpack function vectors
The project SHALL keep generated vectors for every ported Ratpack function, covering several radixes and precisions, all angle units, boundary values (zero, one, negatives, the domain limits) and error cases, and every vector SHALL be replayed by `:calc-core:test` with exact comparison.

#### Scenario: Function replay
- **WHEN** `:calc-core:test` runs
- **THEN** every function vector is replayed and a difference is reported with its id, expected and actual value

#### Scenario: Deferred constants
- **WHEN** the constant vectors replay
- **THEN** the pi-family constants after a growth-branch history are compared too, so no constant is excluded
