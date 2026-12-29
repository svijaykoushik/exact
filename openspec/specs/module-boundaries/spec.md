# module-boundaries Specification

## Purpose

Defines the module structure of the Exact project and the dependency rules that keep the calculation modules independent of Android and UI frameworks, so the engine stays portable and testable on a plain JVM.

## Requirements

### Requirement: Module set
The project SHALL consist of the modules `calc-core`, `calc-units`, `calc-dates` and `app`, all buildable with a single Gradle invocation from the repository root using the committed wrapper.

#### Scenario: Clean build
- **WHEN** a developer runs `./gradlew build` on a machine with JDK 17 and the Android SDK
- **THEN** all four modules compile and their tests pass

### Requirement: Engine modules are pure Kotlin/JVM
`calc-core`, `calc-units` and `calc-dates` SHALL NOT depend, directly or transitively, on any Android, AndroidX, Jetpack Compose, or Glance artifact.

#### Scenario: Forbidden dependency introduced
- **WHEN** a dependency on an `android.*`, `androidx.*` or Compose artifact is added to an engine module
- **THEN** the boundary verification task fails the build and names the module and offending artifact

#### Scenario: Engine tests need no device
- **WHEN** the engine module tests are run
- **THEN** they execute on the JVM without an Android SDK, emulator or device

### Requirement: Engine module dependency direction
`calc-units` and `calc-dates` MAY depend on `calc-core`, but `calc-core` SHALL NOT depend on `calc-units`, `calc-dates` or `app`; `calc-units` and `calc-dates` SHALL NOT depend on each other.

#### Scenario: Reverse dependency
- **WHEN** `calc-core` declares a project dependency on any other module
- **THEN** the boundary verification task fails

### Requirement: Design system confined to the app module
The Even Design System dependency SHALL be declared only by `app`, using the published coordinates and the project's declared minSdk SHALL be no lower than the design system's own minSdk.

#### Scenario: Design system resolves and renders
- **WHEN** the `app` module is built with valid GitHub Packages credentials
- **THEN** `com.even:even-design-system:1.0.0` resolves and a composable wrapped in `EvenTheme` compiles

#### Scenario: Missing credentials
- **WHEN** the build runs without `gpr.user`/`gpr.key` or `GITHUB_ACTOR`/`GITHUB_TOKEN`
- **THEN** the engine modules still build and test successfully, and the `app` module fails with a message naming the missing credentials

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
