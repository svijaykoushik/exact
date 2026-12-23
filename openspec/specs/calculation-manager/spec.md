# calculation-manager Specification

## Purpose

Defines the front end that applications use to drive the calculation engines: sending commands, switching between standard, scientific and programmer modes, resetting, and receiving the display text and flags through callbacks.

## Requirements

### Requirement: Modes and precision
The manager SHALL keep one engine per mode, created on first use, SHALL switch to decimal and clear when a mode is selected, and SHALL use 16-digit precision in standard mode, 32 in scientific mode and 64 in programmer mode.

#### Scenario: Mode change
- **WHEN** the modes scientific, programmer, scientific and standard are selected in turn with keys entered in between
- **THEN** each mode starts cleared and the display after each selection equals the Microsoft engine's

#### Scenario: Independent engines
- **WHEN** a number is entered in standard mode, scientific mode is selected and then standard mode again
- **THEN** the standard engine is cleared by the selection, as the Microsoft manager does

### Requirement: Command dispatch
The manager SHALL deliver every command to the current engine, SHALL send the clear, equals and mode commands first through their own paths, SHALL rewrite the inverse-function commands (inverse sine, cosine, tangent and their hyperbolic, secant-family and exponential forms) into the inverse toggle followed by the base command, and SHALL track the exponential-format toggle.

#### Scenario: Inverse sine
- **WHEN** the inverse-sine command is sent in scientific mode
- **THEN** the engine receives the inverse toggle and then sine, and the expression shows the inverse function

### Requirement: Reset
Reset SHALL return the manager to standard mode, clear each existing engine, restore the degree unit and non-exponential format and, unless told otherwise, clear memory (the list and the engines' own memory value, through the standard engine as the Microsoft manager does). Reset SHALL NOT clear the history lists.

#### Scenario: Reset after scientific work
- **WHEN** the radian unit and the exponential format were selected and reset is called
- **THEN** the next scientific calculation uses degrees and plain format

#### Scenario: Reset keeps history and clears the memory list
- **WHEN** a calculation is completed, a number is stored and reset is called
- **THEN** the history still holds the item and the memory list is empty

### Requirement: Display callbacks
After each command the manager SHALL deliver the primary text and error flag, the expression text and tokens, the parenthesis count and the maximum-digits and binary-operator notifications to its display interface, in the order and with the values the Microsoft manager does.

#### Scenario: Callback values
- **WHEN** `1 ÷ 0 =` is sent
- **THEN** the display interface receives `Cannot divide by zero` with the error flag set

### Requirement: History and memory callbacks
The manager SHALL forward `OnHistoryItemAdded`, `SetMemorizedNumbers` and `MemoryItemChanged` to its display interface, in the order the Microsoft manager reports them.

#### Scenario: Callback order for add
- **WHEN** `MemorizedNumberAdd(0)` is called on a non-empty list
- **THEN** the new list of strings is reported before `MemoryItemChanged(0)`
