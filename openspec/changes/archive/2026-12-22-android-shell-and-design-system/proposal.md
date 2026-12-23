# Proposal

## Why

The engine is complete for the standard and scientific calculators (keys, memory, history, localized separators, paste validation) but nothing can use it: the app is the bootstrap shell (a title and a licenses screen), the engine's manager and callbacks are `internal`, and the view-model logic that Microsoft keeps in C# (`StandardCalculatorViewModel`, `HistoryViewModel`) is not ported. The Even Design System has tokens and a theme but no components, so keypad, display and list pieces must be built. This change delivers the shell, the calculator components on top of the Even tokens and the two calculator screens, for Standard and Scientific only.

## What Changes

- **Public session API in `calc-core`** (`calculator-session`): the one public entry to the engine. A `CalculatorSession` takes keys and manager operations and exposes an immutable `CalculatorState` (display text, expression, error flag, parentheses count, memory list, history list, degree mode, inverse and hyperbolic flags as far as the engine reports them). It ports the pure parts of `StandardCalculatorViewModel` and `HistoryViewModel`: display value handling, `OnPaste` through `CopyPasteValidator`, character-to-key mapping, history item reload, memory item handling, mode change. Everything else in `calc-core` stays `internal`.
- **App shell** (`app-shell`): single activity, state holder that survives rotation, a mode switcher with Standard and Scientific only, history and memory panels, copy and paste, locale-aware display digits, the existing licenses screen kept.
- **Calculator design layer** (`calculator-design-system`): calculator tokens (key roles, spacing, shapes, sizes) mapped onto `EvenTheme.colors` and Material3, and components (display, key, keypad, memory bar, history and memory lists, mode switcher) in the app module, with a written list of gaps to take to the design system repo. No Even token is duplicated.
- Standard and scientific keypads and screens, portrait and landscape, phone and wide layouts.

Out of scope, with where it goes: programmer mode (`ui-programmer`), date calculation and unit conversion screens, currency, graphing; persistence across process death (a later change), widgets, `FormatMessage`-style localized announcements beyond key and result labels, translations other than English (strings are resources and ready for them).

## Capabilities

### New Capabilities
- `calculator-session`: the public, UI-free API and state of a calculator in standard or scientific mode.
- `app-shell`: the activity, state holder, navigation between the two modes, panels, copy and paste, themes and licenses.
- `calculator-design-system`: calculator tokens and components built on the Even Design System, and their accessibility and contrast rules.

### Modified Capabilities
- `module-boundaries`: `app` depends on `calc-core` through its public session package only; the engine package stays internal.

## Impact

- `calc-core`: new public package `session` (and `session` tests); no change to the engine behaviour; existing vectors replay through the session as well.
- `app`: dependencies on `:calc-core`, `androidx.lifecycle` view-model support and Compose test artifacts (versions verified at apply), new packages `shell`, `design`, `standard`, `scientific`; resources (strings, icons).
- `build.gradle.kts`: boundary check extended to the public-surface rule.
- Tests: JVM tests for the session and state holder; instrumented Compose tests run on the attached device; screenshots for review.
- No change to `calc-units`, `calc-dates`, `testdata`, the oracle.
