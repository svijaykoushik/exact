# ratpack-arithmetic Specification

## Purpose

Defines the behaviour of the Kotlin number and rational types that replace Ratpack, so that arithmetic, truncation, snapping and string output match Microsoft Calculator's engine exactly.

## Requirements

### Requirement: Faithful number representation
A number SHALL consist of a sign, an exponent and a sequence of limbs in the engine's internal radix 2^31, and a rational SHALL consist of an unreduced numerator and denominator number. Operations SHALL NOT reduce a rational to lowest terms unless the corresponding Microsoft operation does.

#### Scenario: Unreduced result
- **WHEN** 2/4 is multiplied by 3/6 in a rational context
- **THEN** the result's numerator and denominator limbs equal those the Microsoft engine produces, without any common factor removed

#### Scenario: Limbs are unsigned 32-bit values
- **WHEN** the Microsoft engine returns a limb with the top bit set (as its division by an internal-radix number can)
- **THEN** the port returns the same 32-bit value, and compares and multiplies limbs as unsigned

### Requirement: Per-engine context
All state that Microsoft keeps in file-level globals (ratio, infinite-precision flag, constants, precision the constants were computed for, decimal separator) SHALL live in a context object owned by one engine instance, so that two engines in one process do not influence each other.

#### Scenario: Independent engines
- **WHEN** two contexts are configured with different radix and precision and operations alternate between them
- **THEN** each produces the same results as if it ran alone

#### Scenario: Constants follow the configuration history
- **WHEN** a context is configured for a larger precision and then for a smaller one
- **THEN** its constants are exactly those the Microsoft engine holds after the same two calls (the precomputed table is reloaded and only the smallest-difference constants are recomputed)

#### Scenario: Initial state
- **WHEN** a context is created and configured for the first time with radix 10 and precision 32
- **THEN** it holds the precomputed constants of the Microsoft engine

### Requirement: Exact arithmetic within precision
Addition, subtraction, multiplication and division of numbers and rationals SHALL give exact results (as exact numerator and denominator) whenever their operands and results are within the configured precision, and SHALL otherwise truncate as the Microsoft engine does.

#### Scenario: Exact rational sum
- **WHEN** 1/3 and 1/6 are added at precision 128
- **THEN** the numerator and denominator denote exactly 1/2

#### Scenario: Truncation at precision
- **WHEN** operands whose product exceeds the precision are multiplied
- **THEN** the numerator and denominator are truncated in the same limbs, with the same resulting exponents, as the Microsoft engine

### Requirement: Result snapping
Adding or subtracting two rationals SHALL return zero when the magnitude of the result is below the operands' larger magnitude multiplied by the smallest representable relative difference of the context.

#### Scenario: Cancellation
- **WHEN** two nearly equal rationals are subtracted and the difference is below that threshold
- **THEN** the result is exactly zero

### Requirement: Errors
Division by zero and indefinite results SHALL raise a calculation error carrying the same error code the Microsoft engine raises.

#### Scenario: Divide by zero
- **WHEN** a non-zero rational is divided by zero
- **THEN** a calculation error with the divide-by-zero code is raised

#### Scenario: Undefined
- **WHEN** zero is divided by zero
- **THEN** a calculation error with the indefinite code is raised

### Requirement: Conversions
The port SHALL convert between signed and unsigned 32-bit integers, numbers in any supported radix, and rationals, with the Microsoft results for values at and beyond the integer limits.

#### Scenario: Radix round trip
- **WHEN** a number is converted from radix 16 to the internal radix and back
- **THEN** the result equals the original within the context precision

#### Scenario: Integer limits
- **WHEN** a rational above the unsigned 32-bit range is converted to an unsigned 32-bit integer
- **THEN** a domain error is raised, as in the Microsoft engine

### Requirement: String conversion
The port SHALL parse digit strings (with optional sign, decimal separator and exponent) in radix 2, 8, 10 and 16 and SHALL format numbers in the float, scientific and engineering formats exactly as the Microsoft engine does, including rounding and trailing-zero removal.

#### Scenario: Float format
- **WHEN** the rational 1/3 is formatted in float format, radix 10, precision 16
- **THEN** the text is `0.3333333333333333`

#### Scenario: Scientific format
- **WHEN** a large value is formatted in scientific format
- **THEN** the text uses the Microsoft mantissa and exponent layout

#### Scenario: Engineering format
- **WHEN** a value is formatted in engineering format
- **THEN** the exponent is a multiple of three

### Requirement: Differential verification against the oracle
Every ported operation SHALL be verified by replaying generated Ratpack vectors against the Microsoft oracle's results, compared limb by limb for representations and character by character for strings.

#### Scenario: Replay
- **WHEN** `:calc-core:test` runs
- **THEN** every committed Ratpack vector is replayed and every difference is reported with the vector id, expected value and actual value

### Requirement: Remainder by zero terminates
Taking the remainder of a number by zero SHALL raise a calculation error with the invalid-range code, whereas the Microsoft engine never terminates on that input.

#### Scenario: Zero divisor
- **WHEN** a number is divided with remainder by zero
- **THEN** a calculation error with the invalid-range code is raised and no loop runs forever
