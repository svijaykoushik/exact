# calculator-memory Specification

## Purpose

The memory list of the calculation manager: numbers stored from the display, recalled, added to, subtracted from and cleared individually or all together, and the strings reported for them.

## Requirements

### Requirement: Storing numbers
`MemorizeNumber` SHALL store the engine's current value at the front of the memory list, SHALL drop the oldest items beyond 100, SHALL do nothing when the engine is in an error state, and SHALL report the list of strings through `SetMemorizedNumbers`.

#### Scenario: Newest first
- **WHEN** `1` is entered and stored, then `2` is entered and stored
- **THEN** the reported list is `["2", "1"]`

#### Scenario: Limit
- **WHEN** 101 numbers are stored
- **THEN** the list holds the last 100 stored, the first stored is gone, and the list reported has 100 strings

#### Scenario: Error state
- **WHEN** the engine shows an error and `MemorizeNumber` is called
- **THEN** the list is unchanged and no list is reported

### Requirement: Recall
`MemorizedNumberLoad(i)` SHALL put the stored value of item `i` into the engine as a recalled number and update the display, SHALL do nothing in an error state, and SHALL report the input change.

#### Scenario: Recall an older item
- **WHEN** `1` is stored, `2` is stored, clear is pressed and item 1 is loaded
- **THEN** the primary display shows `1`

#### Scenario: Recall in an operation
- **WHEN** `5 +` is entered, item 0 (holding `3`) is loaded and `=` is pressed
- **THEN** the primary display shows `8` and the expression shows `5 + 3=`

### Requirement: Adding to and subtracting from an item
`MemorizedNumberAdd(i)` and `MemorizedNumberSubtract(i)` SHALL add or subtract the displayed value to or from item `i`, truncated as the engine's memory is for the current mode, report the new strings and then report `MemoryItemChanged(i)`. When the list is empty, add SHALL store the displayed value as a new item and subtract SHALL store the negated value.

#### Scenario: Add
- **WHEN** `5` is stored, `3` is entered and `MemorizedNumberAdd(0)` is called
- **THEN** the list is `["8"]` and `MemoryItemChanged(0)` was reported

#### Scenario: Subtract from an empty list
- **WHEN** `4` is entered and `MemorizedNumberSubtract(0)` is called with no stored item
- **THEN** the list is `["-4"]`

### Requirement: Clearing
`MemorizedNumberClear(i)` SHALL remove item `i` when it exists and otherwise do nothing, and SHALL NOT report the list; `MemorizedNumberClearAll` SHALL empty the list, clear the engine's own memory and report the (empty) list. Reset SHALL clear all memory unless told not to.

#### Scenario: Clear one
- **WHEN** items `["3", "2", "1"]` are stored and item 1 is cleared
- **THEN** the list is `["3", "1"]` and no list was reported by the clear

#### Scenario: Clear out of range
- **WHEN** item 7 of a three-item list is cleared
- **THEN** the list is unchanged

### Requirement: Memory strings
The reported strings SHALL be the stored values formatted for the current engine radix and word size, with digit grouping for that radix, and items whose text is empty SHALL be left out. Selecting a radix SHALL report the list again.

#### Scenario: Hexadecimal list
- **WHEN** `255` is stored in programmer mode and the hexadecimal radix is selected
- **THEN** the reported list is `["FF"]`

#### Scenario: Grouping
- **WHEN** `1234567` is stored in standard mode
- **THEN** the reported list is `["1,234,567"]`

### Requirement: Memory index outside the list
Loading, adding to or subtracting from an item that does not exist in a non-empty list is undefined in the Microsoft manager (it throws out of range); the Kotlin manager SHALL throw an `IndexOutOfBoundsException` and leave the list and the engine unchanged.

#### Scenario: Load past the end
- **WHEN** item 3 of a one-item list is loaded
- **THEN** an `IndexOutOfBoundsException` is thrown and the display is unchanged
