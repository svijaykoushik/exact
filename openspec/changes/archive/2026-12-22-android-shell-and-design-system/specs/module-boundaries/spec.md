# Spec Delta

## ADDED Requirements

### Requirement: App uses the session API only
`app` SHALL depend on `calc-core` and SHALL use only its public packages (`session`, `localization`, `paste`); the verification task SHALL fail when an `app` source file imports from the `engine` or `ratpack` package.

#### Scenario: Engine import
- **WHEN** an `app` source file imports `com.even.calculator.calccore.engine`
- **THEN** the verification task fails and names the file
