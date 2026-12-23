# Spec Delta

## ADDED Requirements

### Requirement: Oracle runs single Ratpack operations
The project SHALL provide an oracle mode that runs one Ratpack operation per request on operands given as raw representations (sign, exponent, limbs) after a stated sequence of context-configuration calls, and reports the raw result or the error code raised.

#### Scenario: Raw result
- **WHEN** an addition of two rationals is requested at radix 10 and precision 128
- **THEN** the oracle returns the result's sign, exponent and limbs for numerator and denominator

#### Scenario: Error code
- **WHEN** a division by zero is requested
- **THEN** the oracle returns the error code Microsoft raises, not a crash

### Requirement: Context history is reproducible
Because the Microsoft engine keeps configuration in process-wide state that depends on earlier configuration calls, every Ratpack request SHALL carry the full history of configuration calls that precede it, and the oracle SHALL run requests with different histories in separate processes.

#### Scenario: Different histories
- **WHEN** two requests have different configuration histories
- **THEN** they are executed in separate oracle processes, so neither sees the other's configuration
