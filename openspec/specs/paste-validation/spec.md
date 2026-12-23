# paste-validation Specification

## Purpose

Decides whether pasted text may be entered in a calculator mode and cuts it into operands, with the rules of the Microsoft `CopyPasteManager`.

## Requirements

### Requirement: Paste validation
`validatePasteExpression(text, mode, numberBase, bitLength, settings)` SHALL return the original text when the mode accepts it and the error marker `NoOp` otherwise. Upstream reads the process-wide `LocalizationSettings`; here the settings are a parameter. Text longer than 512 characters SHALL be rejected. Otherwise localized digits and the decimal separator SHALL be converted to ASCII, the characters of the unwanted set removed and one trailing `=` dropped before the checks below.

#### Scenario: Trailing equals
- **WHEN** `1+2=` is pasted in standard mode
- **THEN** the text is returned unchanged

### Requirement: Paste rejection
`validatePasteExpression` SHALL return `NoOp` for scientific text without a digit, for text with no operands or more than 100, and for text in which any operand does not match a pattern of the mode and base or exceeds the operand limits.

#### Scenario: Accepted
- **WHEN** `12.5` is pasted in standard mode
- **THEN** the text is returned unchanged

#### Scenario: Too long
- **WHEN** 513 digits are pasted
- **THEN** the result is `NoOp`

#### Scenario: Operand length per mode
- **WHEN** 17 digits are pasted in standard mode and in scientific mode
- **THEN** standard gives `NoOp` and scientific returns the text

#### Scenario: Exponent length
- **WHEN** `1e12345` is pasted in standard mode
- **THEN** the result is `NoOp`

#### Scenario: Scientific needs a digit
- **WHEN** `(+-)` is pasted in scientific mode
- **THEN** the result is `NoOp`

### Requirement: Operand extraction
`extractOperands(text, mode)` SHALL ignore characters outside the mode's valid set, treat `+` and `-` at the start, after an operator, after `(` or after `e` (not in programmer mode) as signs and not operators, split at operators, and return an empty list when the operand or exponent limit is exceeded. Without any operator it SHALL return the whole text as one operand.

#### Scenario: Split
- **WHEN** `1+2*3` is extracted in standard mode
- **THEN** the operands are `1`, `2` and `3`

#### Scenario: Sign
- **WHEN** `-1e-5+2` is extracted in standard mode
- **THEN** the operands are `-1e-5` and `2`

### Requirement: Programmer limits
In programmer mode the maximum operand length and value SHALL follow the bit length and base: digits = ceil((bits − sign bit) / bits per digit) with the sign bit only in decimal, and maximum value = all ones in (bits − sign bit) bits. An operand above the maximum SHALL be rejected, except the magnitude of the most negative decimal value; an operand that cannot be read as an unsigned 64-bit number SHALL be rejected.

#### Scenario: Byte limits
- **WHEN** `127` and `128` are pasted in decimal byte mode
- **THEN** `127` is accepted and `128` gives `NoOp`; `-128` is accepted

#### Scenario: Hex prefixes
- **WHEN** `0xFF`, `FFh` and `FF_FF` are pasted in hexadecimal word mode
- **THEN** all three are accepted
