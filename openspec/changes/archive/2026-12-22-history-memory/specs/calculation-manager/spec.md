# Spec Delta

## MODIFIED Requirements

### Requirement: Reset
Reset SHALL return the manager to standard mode, clear each existing engine, restore the degree unit and non-exponential format and, unless told otherwise, clear memory (the list and the engines' own memory value, through the standard engine as the Microsoft manager does). Reset SHALL NOT clear the history lists.

#### Scenario: Reset after scientific work
- **WHEN** the radian unit and the exponential format were selected and reset is called
- **THEN** the next scientific calculation uses degrees and plain format

#### Scenario: Reset keeps history and clears the memory list
- **WHEN** a calculation is completed, a number is stored and reset is called
- **THEN** the history still holds the item and the memory list is empty

## ADDED Requirements

### Requirement: History and memory callbacks
The manager SHALL forward `OnHistoryItemAdded`, `SetMemorizedNumbers` and `MemoryItemChanged` to its display interface, in the order the Microsoft manager reports them.

#### Scenario: Callback order for add
- **WHEN** `MemorizedNumberAdd(0)` is called on a non-empty list
- **THEN** the new list of strings is reported before `MemoryItemChanged(0)`
