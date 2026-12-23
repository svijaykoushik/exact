# ratpack-functions Specification

## Purpose

Kotlin port of the Microsoft Calculator Ratpack function layer: exponentials, logarithms, powers and roots, trigonometric, inverse and hyperbolic functions, factorial, bitwise operations, shifts, remainder and modulo, and the transcendental constants of the growth branch. Each function reproduces the upstream results exactly, including error codes, as verified against the reference oracle.

## Requirements

### Requirement: Exponentials, logarithms, powers and roots
The port SHALL provide `exp`, natural and base-10 logarithm, rational power and root of rationals with the same results, truncation and domain errors as the Microsoft engine.

#### Scenario: Exponential
- **WHEN** `e^1` is computed at radix 10 and precision 32
- **THEN** the numerator and denominator equal those the Microsoft engine returns

#### Scenario: Logarithm of a non-positive number
- **WHEN** the logarithm of zero or of a negative number is requested
- **THEN** a calculation error with the code the Microsoft engine raises is reported

#### Scenario: Power
- **WHEN** a rational is raised to a rational power, including negative bases with integer exponents and zero to the zero
- **THEN** the result, or the error code, equals the Microsoft engine's

### Requirement: Trigonometric, inverse and hyperbolic functions
The port SHALL provide sine, cosine and tangent, their inverses and the hyperbolic functions and inverses, each in degrees, radians and gradians where Microsoft offers the angle-unit variant, with the Microsoft argument scaling, domain checks and truncation.

#### Scenario: Angle units
- **WHEN** `sin(30)` is computed in degrees and `sin(pi/6)` in radians
- **THEN** each equals the Microsoft engine's result for that call

#### Scenario: Domain error
- **WHEN** the inverse sine of a value above one, or `tan(90°)`, is requested
- **THEN** a calculation error with the Microsoft code is reported

### Requirement: Factorial
The port SHALL compute factorial and gamma for integers and for non-integers as the Microsoft engine does, including its limit on the argument.

#### Scenario: Integer factorial
- **WHEN** the factorial of a small non-negative integer is computed
- **THEN** the exact integer is returned

#### Scenario: Out of range
- **WHEN** the argument is beyond the engine's factorial limits
- **THEN** an overflow error, the code the Microsoft engine raises, is reported

### Requirement: Bitwise operations and shifts
The port SHALL provide `and`, `or`, `xor`, left shift and right shift on rationals as the Microsoft engine does, and the 64-bit unsigned conversion that uses them.

#### Scenario: Bitwise
- **WHEN** two integers within the unsigned 32-bit range are combined with `and`, `or` and `xor`
- **THEN** the results equal the Microsoft engine's

#### Scenario: Unsigned 64-bit conversion
- **WHEN** a rational above 2^32 and below 2^64 is converted to an unsigned 64-bit integer
- **THEN** the low and high words equal the Microsoft engine's

### Requirement: Remainder and modulo
`remrat` and `modrat` SHALL give the Microsoft results, `modrat` taking the sign of the divisor, and a zero divisor SHALL raise the Microsoft error for `remrat` and leave the dividend unchanged for `modrat`.

#### Scenario: Negative operands
- **WHEN** a negative rational is reduced modulo a positive one
- **THEN** the result is non-negative and equals the Microsoft engine's

### Requirement: Transcendental constants
Configuring a context for a precision beyond the precomputed table SHALL compute `pi`, `two_pi`, `pi_over_two`, `one_pt_five_pi`, `e_to_one_half`, `rat_exp`, `ln_ten`, `ln_two`, `rad_to_deg` and `rad_to_grad` with the Microsoft algorithm, so the context holds exactly the constants the Microsoft engine holds after the same configuration history.

#### Scenario: Growth branch constants
- **WHEN** a context is configured for radix 10 and precision 128
- **THEN** every constant, including those above, equals the oracle's dump limb by limb

#### Scenario: No placeholder hook
- **WHEN** a context is configured for any supported radix and precision
- **THEN** configuration completes without a hook having to be installed
