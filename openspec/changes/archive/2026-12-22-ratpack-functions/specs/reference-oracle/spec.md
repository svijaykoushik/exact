# Spec Delta

## ADDED Requirements

### Requirement: Oracle runs the Ratpack function layer
The Ratpack oracle mode SHALL also run exponential, logarithm, power, root, trigonometric, inverse trigonometric, hyperbolic, factorial, bitwise, shift, remainder and modulo operations, with the angle unit as an argument where the Microsoft function takes one, and report the raw result, the error code raised, or the absence of a result.

#### Scenario: Angle argument
- **WHEN** a sine is requested in gradians
- **THEN** the oracle applies the gradian scaling and returns the raw result

#### Scenario: Runaway input
- **WHEN** an operation does not finish within the generator's time limit
- **THEN** the generator stops and names the request instead of skipping it silently
