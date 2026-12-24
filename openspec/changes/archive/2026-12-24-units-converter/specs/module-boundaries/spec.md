## MODIFIED Requirements

### Requirement: App uses the session API only
`app` SHALL depend on `calc-core` and `calc-units`. From `calc-core` it SHALL use only the public packages (`session`, `localization`, `paste`); from `calc-units` it SHALL use the public converter classes (`UnitConverter`, `ConverterState`, `ConverterKey`, `UnitCategory`, `ConverterUnit`). The verification task SHALL fail when an `app` source file imports from the `engine` or `ratpack` package of `calc-core`.

#### Scenario: Engine import
- **WHEN** an `app` source file imports `com.even.calculator.calccore.engine`
- **THEN** the verification task fails and names the file

#### Scenario: Converter use
- **WHEN** an `app` source file imports `com.even.calculator.calcunits.UnitConverter`
- **THEN** the verification task passes
