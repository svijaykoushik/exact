# calculator-history Specification

## Purpose

The history of finished calculations kept for the standard and scientific calculators: what an item holds, how many are kept, how items are added and removed, and when the engine reports a new item.

## Requirements

### Requirement: History item content
A history item SHALL hold the expression tokens (text with an index each), the expression commands, the expression text (the token texts joined by single spaces, so a token that carries its own spaces, as an operator does, leaves several spaces) and the result text, exactly as the Microsoft engine produces them for the finished calculation. An item is added when the calculation is completed with the equals key, not by a unary function alone.

#### Scenario: Binary calculation
- **WHEN** `2 + 3 =` is entered in standard mode
- **THEN** the history holds one item with expression `2   +   3 =` and result `5`

#### Scenario: Unary calculation
- **WHEN** `9` and the square-root key are entered in standard mode
- **THEN** the history holds no item yet

#### Scenario: Unary calculation completed
- **WHEN** `9`, the square-root key and `=` are entered in standard mode
- **THEN** the history holds an item with expression `√( 9 ) =` and result `3`

### Requirement: Adding items
The engine SHALL add an item when a calculation is completed in standard or scientific mode, and SHALL report the item's index through `OnHistoryItemAdded`; the programmer engine SHALL keep no history. The list SHALL keep at most 20 items: adding to a full list SHALL drop the oldest item and report index 19.

#### Scenario: Index of the new item
- **WHEN** three calculations are completed in standard mode
- **THEN** `OnHistoryItemAdded` was reported with indexes 0, 1 and 2

#### Scenario: Full list
- **WHEN** 21 calculations are completed in standard mode
- **THEN** the list holds the last 20 calculations and the 21st was reported with index 19

#### Scenario: Programmer mode
- **WHEN** `2 + 3 =` is entered in programmer mode
- **THEN** no history item is added and no item is reported

### Requirement: Separate lists per mode
Standard and scientific mode SHALL keep separate lists; the manager's current list SHALL be the one of the last standard or scientific mode selected, and selecting programmer mode SHALL leave the current list as it was.

#### Scenario: Separate lists
- **WHEN** a calculation is completed in standard mode and another in scientific mode
- **THEN** the standard list holds the first and the scientific list holds the second

#### Scenario: Programmer mode keeps the previous list
- **WHEN** programmer mode is selected after scientific mode
- **THEN** the current list is the scientific list

### Requirement: Removing, clearing and loading items
`RemoveHistoryItem(i)` SHALL remove item `i` and return true when it exists and otherwise return false; `ClearHistory` SHALL empty the current list; `SetHistoryItems` SHALL add each given item to the current list and report each index. Reset SHALL NOT clear any history. Reading an item that does not exist SHALL throw an `IndexOutOfBoundsException`.

#### Scenario: Remove
- **WHEN** a list of three items has item 1 removed
- **THEN** true is returned and the list holds the first and third items

#### Scenario: Remove out of range
- **WHEN** item 5 of a three-item list is removed
- **THEN** false is returned and the list is unchanged

#### Scenario: Reset keeps history
- **WHEN** reset is called after a calculation
- **THEN** the history still holds the item

### Requirement: History item load mode
While the history-item load mode is on, the manager SHALL NOT forward the primary display and expression display callbacks of its engines; all other callbacks SHALL be forwarded.

#### Scenario: Load mode on
- **WHEN** the load mode is on and a key is sent
- **THEN** no primary or expression display is delivered, and the input-changed notification is delivered
