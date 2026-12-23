# calculator-input Specification

## Purpose

Defines how typed keys build the number being entered in the calculator: digits, decimal point, exponent, sign and backspace, the limits on its length, and how the entered text becomes an exact rational number.

## Requirements

### Requirement: Digit and decimal entry
The input SHALL accept digits valid for the current radix and at most one decimal point, SHALL ignore a second decimal point, and SHALL show the entered text without grouping while it is being typed, exactly as the Microsoft engine does.

#### Scenario: Second decimal point
- **WHEN** the keys `1 . 5 . 2` are entered in standard mode
- **THEN** the display shows `1.52`

#### Scenario: Backspace
- **WHEN** the keys `1 2 3` and two backspaces are entered
- **THEN** the display shows `1`

### Requirement: Entry length limit
The input SHALL stop accepting digits once the maximum number of digits for the current mode, radix and word size is reached, and SHALL report that the limit was reached through the display callback; the digits already entered SHALL be unchanged.

#### Scenario: Too many digits in standard mode
- **WHEN** `1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0` is entered in standard mode
- **THEN** the display shows `1,234,567,890,123,456`

#### Scenario: Digit that would exceed the word
- **WHEN** `9223372036854775808` is entered digit by digit in programmer mode with a 64-bit word in decimal
- **THEN** the last digit is ignored and the display shows `922,337,203,685,477,580`

#### Scenario: Digit that would exceed a byte
- **WHEN** `1 2 8` is entered, the byte word size is selected, and `1 2 8` is entered again in programmer mode
- **THEN** the second entry stops after `12`

### Requirement: Sign and exponent
The input SHALL toggle the sign of the number being entered, SHALL support beginning an exponent in decimal, and SHALL keep the mantissa and exponent as separate signed parts when it renders the text.

#### Scenario: Negating in hexadecimal
- **WHEN** the hexadecimal radix is selected, `2 5 5` and the sign key are entered in programmer mode
- **THEN** the display shows `FFFF FFFF FFFF FDAB` and the expression shows `negate(255)`

#### Scenario: Entering an exponent
- **WHEN** `1`, the exponent key and `2 0` are entered in scientific mode
- **THEN** the display shows `1.e+20`

### Requirement: Entry to rational conversion
The input SHALL convert the entered text to an exact rational number in the current radix and precision, including the decimal part and exponent, without going through floating point.

#### Scenario: Decimal fraction
- **WHEN** `0 . 1 + 0 . 2 =` is entered in standard mode
- **THEN** the result is exactly `0.3`
