# calculator-engine Specification

## Purpose

Defines the behaviour of the calculator's keystroke state machine: how commands combine entered numbers, operators, functions, parentheses and modes into the result shown on the display and the text of the expression, matching Microsoft Calculator exactly.

## Requirements

### Requirement: Binary operators and repetition
The engine SHALL combine two numbers with `+`, `−`, `×` and `÷`, SHALL replace a pending operator when another operator follows it, and SHALL repeat the last operation and operand when equals is pressed again.

#### Scenario: Operator replaced
- **WHEN** the keys `5 + × 3 =` are entered in standard mode
- **THEN** the display shows `15` and the expression shows `5 × 3=`

#### Scenario: Repeated equals
- **WHEN** the keys `2 × 3 = = =` are entered in standard mode
- **THEN** the display shows `54` and the expression shows `18 × 3=`

#### Scenario: Equals after a new operand
- **WHEN** `5 + 3 = 7 =` is entered in standard mode
- **THEN** the display shows `10` and the expression shows `7 + 3=`

### Requirement: Precedence and parentheses
In scientific and programmer modes the engine SHALL evaluate with operator precedence and parentheses; in standard mode it SHALL evaluate strictly left to right. Closing a parenthesis that was never opened SHALL be reported through the display callback, and an unclosed parenthesis SHALL be closed by equals.

#### Scenario: Precedence
- **WHEN** `2 + 3 × 4 =` is entered in scientific mode
- **THEN** the display shows `14`

#### Scenario: Left to right in standard mode
- **WHEN** `2 + 3 × 4 =` is entered in standard mode
- **THEN** the display shows `20`

#### Scenario: Parentheses
- **WHEN** `( 2 + 3 ) × 4 =` is entered in scientific mode
- **THEN** the display shows `20` and the expression shows `(2 + 3) × 4=`

#### Scenario: Unclosed parenthesis
- **WHEN** `( 1 + 2 =` is entered in scientific mode
- **THEN** the display shows `3` and the expression shows `(1 + 2)=`

### Requirement: Unary and scientific functions
The engine SHALL apply square root, square, cube, reciprocal, percent, negate, factorial, logarithms, powers, roots, trigonometric, inverse and hyperbolic functions and the other scientific functions of the Microsoft engine to the displayed value, using the Ratpack functions with the mode's precision and the selected angle unit, and SHALL rewrite the expression text as the Microsoft engine does.

#### Scenario: Reciprocal
- **WHEN** `4` then the reciprocal key are entered in standard mode
- **THEN** the display shows `0.25` and the expression shows `1/(4)`

#### Scenario: Nested functions
- **WHEN** `9` then square twice are entered in standard mode
- **THEN** the display shows `6,561` and the expression shows `sqr(sqr(9))`

#### Scenario: Angle unit
- **WHEN** `3 0` then sine are entered in scientific mode with the degree unit
- **THEN** the display shows `0.5` and the expression shows `sin₀(30)`

#### Scenario: Percent
- **WHEN** `5 0 + 1 0 %` is entered in standard mode
- **THEN** the display shows `5` and the expression shows `50 + 5`

### Requirement: Error states
The engine SHALL enter an error state with the Microsoft message when an operation fails (division by zero, undefined result, invalid input, overflow), SHALL flag the error through the display callback, and SHALL accept only the commands the Microsoft engine accepts until the error is cleared.

#### Scenario: Division by zero
- **WHEN** `1 ÷ 0 =` is entered in standard mode
- **THEN** the display shows `Cannot divide by zero`, the error flag is set and the expression shows `1 ÷ `

#### Scenario: Zero over zero
- **WHEN** `0 ÷ 0 =` is entered in standard mode
- **THEN** the display shows `Result is undefined` and the error flag is set

#### Scenario: Invalid input
- **WHEN** `2`, negate and square root are entered in standard mode
- **THEN** the display shows `Invalid input` and the expression shows `√(-2)`

### Requirement: Programmer mode
In programmer mode the engine SHALL work on integers in binary, octal, decimal or hexadecimal with 64-, 32-, 16- or 8-bit words, SHALL wrap or sign-extend results to the word size, and SHALL support the bitwise, shift and rotate operations of the Microsoft engine.

#### Scenario: Hexadecimal display
- **WHEN** `2 5 5` then the hexadecimal radix are entered in programmer mode
- **THEN** the display shows `FF`

#### Scenario: Word size
- **WHEN** `1 2 8` then the byte word size are entered in programmer mode in decimal
- **THEN** the display shows `-128`

#### Scenario: Shift
- **WHEN** `5` left-shift `2 =` is entered in programmer mode
- **THEN** the display shows `20` and the expression shows `5 Lsh 2=`

### Requirement: Display text
The engine SHALL format the displayed number with the decimal separator, digit grouping and rounding of the Microsoft engine for the mode's precision (16 digits in standard mode, 32 in scientific mode, 64 in programmer mode), SHALL switch to exponential format when the Microsoft engine does, and SHALL use the en-US strings and separators in this version.

#### Scenario: Grouping
- **WHEN** `2 ^ 1 0 =` is entered in scientific mode
- **THEN** the display shows `1,024`

#### Scenario: Repeating fraction
- **WHEN** `1 ÷ 3 =` is entered in standard mode
- **THEN** the display shows `0.3333333333333333`

#### Scenario: Rounding is not carried
- **WHEN** `1 ÷ 3 = × 3 =` is entered in standard mode
- **THEN** the display shows `1` and the expression shows `0.3333333333333333 × 3=`

### Requirement: Expression text and tokens
The engine SHALL deliver the expression as the same sequence of text tokens, with the same token positions, that the Microsoft engine produces for every keystroke, including after repetition, operator changes, unary functions and parentheses.

#### Scenario: Expression after each key
- **WHEN** a keystroke sequence is entered one key at a time
- **THEN** the expression delivered after each key equals the Microsoft engine's expression for that prefix

### Requirement: Random numbers
The random-number command SHALL display a value in [0, 1), taken from fixed-point text with as many decimals as the mode's precision, SHALL do nothing in integer (programmer) mode as the Microsoft engine does, and the random source SHALL be replaceable so that tests are repeatable.

#### Scenario: Injected source
- **WHEN** the random source returns `0.25` and the random key is pressed in standard mode
- **THEN** the display shows `0.25`

### Requirement: Immediate memory
The engine SHALL keep one memory value that the store, recall, add, subtract and clear commands set and use, SHALL truncate it to the word size in programmer mode, and recalling SHALL act as entering the number.

#### Scenario: Store and recall
- **WHEN** `3` store, `5 +` recall and `=` are entered in standard mode
- **THEN** the display shows `8` and the expression shows `5 + 3=`

### Requirement: Not provided in this version
The history list, the manager's memory list and localization SHALL not be part of this version, and the engine SHALL deliver the history line to a history sink interface that has no implementation here, so completing a calculation neither fails nor stores anything.

#### Scenario: History sink absent
- **WHEN** a calculation completes with no history sink installed
- **THEN** the display and expression are those of the Microsoft engine and no history is kept

### Requirement: Locale separators in the engine
A `CalculatorManager` built with `LocalizationSettings` SHALL answer the engine's `sDecimal`, `sThousand` and `sGrouping` strings from them and every other string as before, so that digit grouping, the decimal symbol typed and shown, and the input limit use the locale's separators. A manager built without settings SHALL behave as before. The digits of the display remain ASCII; converting them is the caller's step.

#### Scenario: Decimal comma
- **WHEN** the settings have `,` as decimal separator and `1`, `.`, `5` are entered
- **THEN** the primary display shows `1,5`

#### Scenario: Indian grouping
- **WHEN** the settings have `,` as group separator and grouping `3;2;0` and `1234567` is entered
- **THEN** the primary display shows `12,34,567`

#### Scenario: Default unchanged
- **WHEN** a manager is built without settings
- **THEN** every committed vector replays with zero differences
