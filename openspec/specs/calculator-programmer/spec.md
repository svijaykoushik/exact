# calculator-programmer Specification

## Purpose

The programmer mode of a calculator session: radix and word size, the bitwise and shift keys, which keys are enabled, the value in each radix, bit toggling and paste, as the Microsoft programmer calculator behaves.

## Requirements

### Requirement: Programmer mode in the session
A session SHALL be creatable in, and switchable to, programmer mode. Selecting it SHALL clear the error flag, set the decimal radix, use 64-digit precision, keep the memory list and report it again; a programmer calculator that has not been used before has the QWORD word, and one used before keeps its word, as the engine does. The mode SHALL keep no history: the state's history list SHALL be empty and history operations SHALL change nothing.

#### Scenario: Enter programmer mode
- **WHEN** a standard session switches to programmer mode
- **THEN** the radix is decimal, the word size is 64 bits, the primary text is `0` and the history list is empty

#### Scenario: Memory kept
- **WHEN** `7` is stored in standard mode and the session switches to programmer mode
- **THEN** the memory list still holds `7`

### Requirement: Radix and word size
The session SHALL offer `setRadix` (binary, octal, decimal, hexadecimal) and `setWordSize` (QWORD 64, DWORD 32, WORD 16, BYTE 8), each sending the engine command the Microsoft view model sends. Changing the radix SHALL show the current value in the new radix; changing the word size SHALL truncate or sign-extend the value as the engine does. The state SHALL report the current radix and word size.

#### Scenario: Radix in an error
- **WHEN** the display shows an error and a radix is selected
- **THEN** the error is cleared and the radix is applied

#### Scenario: Word size in an error
- **WHEN** the display shows an error and a word size is selected
- **THEN** the error is cleared and the word size is not changed, because the word commands are not recoverable, as in the Microsoft view model

#### Scenario: Hexadecimal
- **WHEN** `2 5 5` is entered in decimal and the hexadecimal radix is selected
- **THEN** the primary text is `FF` and the radix is hexadecimal

#### Scenario: Byte word
- **WHEN** `1 2 8` is entered in decimal and the byte word size is selected
- **THEN** the primary text is `-128` and the word size is 8

### Requirement: Programmer keys
`Key` SHALL include the hexadecimal digits A to F, And, Or, Xor, Nand, Nor, Not, left shift, right shift, logical right shift, rotate left, rotate right, rotate left through carry and rotate right through carry, each mapped to the same engine command as the Microsoft keypad. The engine SHALL ignore keys that do not apply to the mode, as it does; the session SHALL add no filtering of its own beyond enabling.

#### Scenario: Shift
- **WHEN** `5`, left shift, `2` and equals are pressed in programmer mode
- **THEN** the primary text is `20`

#### Scenario: Bitwise and
- **WHEN** `12`, And, `10` and equals are pressed in programmer mode in decimal
- **THEN** the primary text is `8`

### Requirement: Key enabling
The state SHALL say which digit keys are enabled for the radix: 0 to 1 in binary, 0 to 7 in octal, 0 to 9 in decimal, 0 to 9 and A to F in hexadecimal (as the `ProgrammerRadixPanel` enables them). Pressing a disabled digit through the session SHALL be ignored with no state change.

#### Scenario: Binary
- **WHEN** the binary radix is selected
- **THEN** only `0` and `1` are reported enabled and pressing `2` leaves the state unchanged

### Requirement: Radix renderings
The state SHALL hold the current value as text in all four radixes (hexadecimal, decimal, octal, binary), taken from the engine's `GetResultForRadix` with precision 64 and digit grouping, in the locale's digits, so a screen can show them as the Microsoft radix panel does. The binary text SHALL get leading zeros up to a whole nibble unless the value is 0 (`AddPadding`). When the engine returns no hexadecimal text, all four SHALL show the display text. An error SHALL leave them empty.

#### Scenario: All four
- **WHEN** `1 0` is entered in decimal
- **THEN** the renderings are hexadecimal `A`, decimal `10`, octal `12`, binary `1010`

#### Scenario: Binary padding
- **WHEN** `1` is entered in decimal
- **THEN** the binary rendering is `0001`, and after clear it is `0`

### Requirement: Bit pattern and toggling
The state SHALL hold the bits of the current value for the word size (index 0 is the least significant bit). `toggleBit(index)` SHALL flip that bit through the engine's bit-edit command, update the display, and be ignored for an index outside the word size. The bit-edit commands are recoverable: in an error the error SHALL be cleared and the bit flipped.

#### Scenario: Toggle
- **WHEN** the value is `0` and `toggleBit(3)` is called
- **THEN** the primary text is `8` and bit 3 is set

#### Scenario: Out of range
- **WHEN** the word size is 8 bits and `toggleBit(8)` is called
- **THEN** the state is unchanged

#### Scenario: In an error
- **WHEN** `1/0=` is entered and `toggleBit(0)` is called
- **THEN** the error is cleared and the primary text is `1`

### Requirement: Programmer paste
`paste(text)` in programmer mode SHALL validate with `CopyPasteValidator` using the current radix and word size, and enter accepted text as the Microsoft app does. Rejected text SHALL show the error "Invalid input" as in the other modes.

#### Scenario: Hex paste
- **WHEN** the hexadecimal radix is selected and `FF` is pasted
- **THEN** the paste is accepted and the primary text is `FF`

#### Scenario: Over the word
- **WHEN** the byte word size is selected in decimal and `300` is pasted
- **THEN** the paste is rejected

### Requirement: Programmer session vectors
The session vectors SHALL include programmer sequences (radix and word selection, digits, bit operations, shifts, toggles) generated from the oracle and replayed through the session with exact comparison of primary text, expression text, error flag, memory, radix renderings and bits.

#### Scenario: Replay
- **WHEN** the programmer session vectors are replayed
- **THEN** every compared field equals the recorded one
