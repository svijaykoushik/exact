# Tasks

## 1. Public session API in calc-core

- [x] 1.1 Read `StandardCalculatorViewModel.cs`, `HistoryViewModel.cs`, `MapCharacterToButtonId` and `OnPaste` completely; write the list of ported members and of members left out (with reason) at the top of `session/CalculatorSession.kt`
- [x] 1.2 `Key` (standard and scientific key set from the Microsoft views), `CalculatorState`, `HistoryEntry`, `CalculatorSession` (press, paste, memory and history operations, mode change); Microsoft header on files derived from the C#; engine types stay `internal`
- [x] 1.3 Name-to-key table and `gen_session.py` and `testdata/session-vectors.tsv` (oracle expectations for the view model's mode and radix sequence, taken from the engine and memory-history vectors that use only session keys) replayed through the session (exact comparison of primary, expression, error, memory and history); vectors that press a key in an error are counted and skipped
- [x] 1.4 Tests: paste (accepted, rejected, negate stack, parentheses), copy value (ASCII digits), history select and delete, memory handlers with out-of-range indexes, mode change (radix, precision, memory kept, history per mode), localized display; transcribe applicable upstream view-model test assertions
- [x] 1.5 Boundary check: fail when an app file imports `engine` or `ratpack`; test the check with a planted import in a sandbox copy

## 2. App foundation

- [x] 2.1 Add `:calc-core` and the verified lifecycle and test dependencies to `app`; record each coordinate and the check that it resolves
- [x] 2.2 `CalculatorViewModel` (state flow of `CalculatorState`, intents, locale settings from the device), JVM tests with a fake mode store (the clipboard belongs to the screen; pasted text enters through `paste(text)`, tested accept and reject)
- [x] 2.3 `docs/design-system-gaps.md` (spacing, shape, key-state and elevation tokens missing in Even 1.0.0, each with the local stand-in) and the `design` package tokens: dimensions, key roles resolved only from Even and Material colors (operators in primary with `onPrimary`, a selected state for the pending operator)
- [x] 2.4 Contrast test: every role pair and the display, light and dark, at least 4.5 to 1; where an Even pair fails (`onSecondary` on `amber` in light), choose the better of `ink` and the on-color per theme and add the failure to the gaps list; test that operators resolve to primary and `onPrimary`

## 3. Components

- [x] 3.1 `CalcDisplay` (expression line, primary line with measured shrink then scroll, one accessibility element, long-press menu)
- [x] 3.2 `CalcKey` with `KeyRow`/`SessionKey` in place of a separate `KeyGrid` (roles, pressed, focused and selected states, 48 dp minimum, content descriptions as string resources)
- [x] 3.3 `MemoryBar`, `MemoryPanel`, `HistoryPanel` (sheet and docked), `ModeSwitcher`
- [x] 3.4 Icons: show the Streamline family previews to the user, record the choice, import as vector drawables with attribution if required

## 4. Screens and shell

- [x] 4.1 Standard screen: keypad, display, memory bar, history, portrait and landscape
- [x] 4.2 Scientific screen: numeric block, function groups (Algebra, Trig, Numbers) as swipeable tabs with the 2nd, hyp and rec toggles, degree mode and F-E, portrait and landscape
- [x] 4.3 Shell: mode switcher with the last mode remembered, overflow menu with licenses, copy and paste with a snackbar for rejection, edge-to-edge insets, system theme
- [x] 4.4 Wide layout at 600 dp and more: docked history and memory panels

## 5. Verification

- [x] 5.1 Instrumented Compose tests on the device: `2+3=`, memory store and recall, history select and delete, mode switch, rotation keeps state, paste accept and reject, touch size and description for all keys of both screens, narrow and wide widths
- [x] 5.2 Screenshots of both screens in light and dark, portrait and landscape from the device, reviewed against the Even tokens and the contrast results; defects fixed or listed
- [x] 5.3 Mutation check of the session (negated conditions, flipped comparisons, deleted calls) against its tests
- [x] 5.4 `NOTICE` and READMEs (derived files, app structure, how to run instrumented tests), license header check for the session files, clean build with credentials at build time, test time and APK size reported, `openspec validate android-shell-and-design-system --strict`

## Findings during apply

- Android's regex engine rejects `Pattern.UNICODE_CHARACTER_CLASS`, so every paste crashed on the device while the JVM tests passed. `CopyPasteValidator` now compiles without the flag where the flag is not supported (ICU's `\d` and `\s` are Unicode-aware); the instrumented paste tests cover it.
- Landscape on a phone (about 390 dp high) shows the keypad in a scroll area: two or three rows are visible at once. Listed as a known limitation.
