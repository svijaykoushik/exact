# Spec Delta

## ADDED Requirements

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
