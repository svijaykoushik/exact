# Proposal

## Why

The four-segment mode switcher shares the top row with an overflow menu that holds a single item (open-source licenses). The segment labels are cramped (they shrink to 9 sp), the overflow menu is a heavy affordance for one entry, and neither scales to more calculators. Microsoft Calculator, the upstream this app ports, solves this with a left navigation pane: the pinned upstream commit and current `main` both use a `NavigationView` with `PaneDisplayMode="LeftMinimal"` and both display-mode thresholds at `Infinity`, so it is always a modal pane opened by a hamburger at the top left, with the modes grouped and settings at the bottom. Following that pattern gives the modes room and a natural home for Licenses.

## What Changes

- Add a modal navigation drawer on the left, opened by a hamburger button at the top left, at every window width (it never docks, as upstream).
- The drawer lists the modes in two groups, Calculator (Standard, Scientific, Programmer) and Converter, with the selected mode marked, and an open-source licenses entry below a divider.
- The top bar becomes the hamburger and the name of the current mode.
- **BREAKING (UI)**: remove the segmented mode switcher and the overflow menu; switching mode takes two touches (open the drawer, pick a mode) instead of one.
- Picking a mode or Licenses closes the drawer; the system back action closes an open drawer before anything else.
- The docked history panel on wide windows, the history and memory sheets and every calculation behavior are unchanged.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `app-shell`: "Modes offered" (the mode switcher becomes the navigation drawer) and "Locale and theme" (licenses are reached from the drawer, not the overflow menu); adds a requirement for the navigation drawer itself.

## Impact

- Code (`app`): `design/ModeSwitcher.kt` is replaced by a drawer composable; `TopBar` and the `overflow` state in `shell/CalculatorScreen.kt` are rewritten; strings `mode_switcher`, `menu_more` and the `ic_more_vert` drawable go, a menu icon and drawer strings come.
- Tests: instrumented tests that click `mode-*` tags or the `overflow` tag (`CalculatorFlowTest`, `ConverterFlowTest`) must open the drawer first.
- No change to `calc-core`, `calc-units`, `calc-dates`, `license-compliance` (the notice stays reachable from within the app) or any other spec; no new dependency is expected (Material 3 `ModalNavigationDrawer`, to be verified in the design).
- Disclosed deviation: this matches upstream's navigation pattern; the extra touch to switch mode is accepted.
