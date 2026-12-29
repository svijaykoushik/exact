## MODIFIED Requirements

### Requirement: Application identity
The Android application SHALL use the application id and namespace `io.github.svijaykoushik.exact` and SHALL present the display name "Calculator" to users.

#### Scenario: Package name
- **WHEN** the debug APK is built
- **THEN** its manifest package and application id are `io.github.svijaykoushik.exact`

#### Scenario: Display name
- **WHEN** the debug APK is built
- **THEN** its application label is "Calculator" and the app's on-screen title shows the same name

### Requirement: App uses the session API only
`app` SHALL depend on `calc-core` and `calc-units`. From `calc-core` it SHALL use only the public packages (`session`, `localization`, `paste`); from `calc-units` it SHALL use the public converter classes (`UnitConverter`, `ConverterState`, `ConverterKey`, `UnitCategory`, `ConverterUnit`). The verification task SHALL fail when an `app` source file imports from the `engine` or `ratpack` package of `calc-core`.

#### Scenario: Engine import
- **WHEN** an `app` source file imports `io.github.svijaykoushik.exact.calccore.engine`
- **THEN** the verification task fails and names the file

#### Scenario: Converter use
- **WHEN** an `app` source file imports `io.github.svijaykoushik.exact.calcunits.UnitConverter`
- **THEN** the verification task passes
