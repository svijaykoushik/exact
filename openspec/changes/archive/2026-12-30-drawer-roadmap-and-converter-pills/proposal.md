# Proposal

## Why

Several navigation and converter affordances are currently unclear or incomplete for users: Programmer mode's UI is not yet intuitive enough to present as final, the planned Date calculator and Currency conversion modes are not surfaced in the app's navigation to communicate the roadmap, the Unit converter's category and unit selectors look like plain text rather than dropdowns, and there is no in-app link to the open-source repository.

## What Changes

- **Programmer Beta badge**: Mark Programmer mode with a `Beta` badge both in the navigation drawer and in the top bar when Programmer mode is active.
- **Coming soon roadmap entries**: Add muted, non-clickable `Date calculator` (under **Calculator**) and `Currency` (under **Converter**) entries with a `Coming soon` badge in the navigation drawer.
- **Project link in drawer**: Add a clickable GitHub project link (`https://github.com/svijaykoushik/exact`) with a GitHub icon below `Open-source licenses` in the navigation drawer.
- **Unit converter dropdown pills**: Replace the bare `TextButton` triggers for category and unit selection in `ConverterScreen` with `ActionChip`-style pills bearing the `▾` indicator and `DropdownMenu` styled with `EvenTheme.colors.card`, matching the `Trigonometry ▾` and `ƒunctions ▾` triggers in Scientific mode.

## Capabilities

### New Capabilities
<!-- None -->

### Modified Capabilities
- `app-shell`: Add `Beta` indicator for Programmer mode (drawer and top bar), muted non-clickable `Coming soon` roadmap entries (`Date calculator`, `Currency`) in the navigation drawer, and a GitHub project link below `Open-source licenses`.
- `unit-converter-screen`: Require the category and unit picker triggers to render as pill controls with an inverted-triangle (`▾`) dropdown indicator matching Scientific mode's flyout triggers.

## Impact

- `app/src/main/java/io/github/svijaykoushik/exact/design/NavigationDrawer.kt`
- `app/src/main/java/io/github/svijaykoushik/exact/shell/CalculatorScreen.kt`
- `app/src/main/java/io/github/svijaykoushik/exact/units/ConverterScreen.kt`
- `app/src/main/res/values/strings.xml` and drawable resources (GitHub icon)
- Existing Compose UI tests (`CalculatorFlowTest.kt`, `ConverterFlowTest.kt`) and new assertions for drawer badges/links and converter pills.
