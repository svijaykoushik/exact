# Spec Delta

## ADDED Requirements

### Requirement: Manager operations in vectors
A command list MAY contain manager operations next to keys: `MemorizeNumber`, `MemorizedNumberClearAll`, `ClearHistory` (no argument) and `MemorizedNumberLoad`, `MemorizedNumberAdd`, `MemorizedNumberSubtract`, `MemorizedNumberClear`, `RemoveHistoryItem` (one index, written `Name:index`). The names and their meaning SHALL be defined in one file of the vector set, and the validator SHALL reject an unknown name or a missing or non-numeric index and name the vector.

#### Scenario: Operation with an index
- **WHEN** a vector contains `MemorizedNumberLoad:1`
- **THEN** the validator accepts it and the replay calls the load for item 1

#### Scenario: Unknown operation
- **WHEN** a vector contains `MemorizedNumberLoad:x`
- **THEN** the validator rejects the file and names the vector id

### Requirement: Manager state column
A file MAY declare a state column. Its value SHALL list, in fixed order, the last memory strings reported, the items of the current history list (expression and result, and the serialized commands) and the counts of history-added, memory-changed and memory-list notifications, and SHALL be compared exactly.

#### Scenario: State asserted
- **WHEN** a vector with a state column is replayed and the manager's memory list differs
- **THEN** the replay fails and names the vector id and the first differing part
