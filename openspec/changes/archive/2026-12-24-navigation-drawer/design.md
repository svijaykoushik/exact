# Design

## Context

The top row of `CalculatorScreen` is a `TopBar` holding `ModeSwitcher` (a Material 3 `SingleChoiceSegmentedButtonRow` over `AppMode.values()`) and an overflow `IconButton` with a `DropdownMenu` of one item. `MainActivity` keeps a `showLicenses` flag and swaps `CalculatorScreen` for `LicensesScreen`; `onOpenLicenses` is already passed down. The app mode lives in `CalculatorViewModel.appMode` and survives rotation. See proposal.md for motivation and the upstream check (`LeftMinimal`, thresholds `Infinity`).

## Goals / Non-Goals

**Goals:**
- A left modal drawer reached from a top-left hamburger at every width, replacing the segmented switcher and overflow menu.
- Reuse the existing `AppMode`, `setAppMode` and `onOpenLicenses` wiring; no state-holder change.

**Non-Goals:**
- A permanent or rail navigation on wide windows, an edge-swipe gesture to switch mode, a Settings or About entry, or any change to the history or memory panels.
- Changing mode persistence or the licenses screen itself.

## Decisions

- **Material 3 `ModalNavigationDrawer` with `ModalDrawerSheet` and `NavigationDrawerItem`.** It gives scrim, back handling, swipe-to-close and selected semantics. The Even Design System has no drawer component (it supplies only color tokens, confirmed by the project owner), so the toolkit drawer is used and its container, item and scrim colors are set from `EvenTheme` color tokens, with no color literals. Alternative: a hand-built sheet, rejected as it would duplicate what the toolkit provides. Material 3 is already on the classpath (the current code imports it).
- **Modal at all widths, `gesturesEnabled` limited to closing.** Matches upstream and keeps the wide layout (docked history panel) untouched. Opening by edge swipe is off so it cannot collide with the function-group swipe in the scientific keypad and the bottom-sheet drag; the hamburger is the way in.
- **Drawer state is hoisted into `CalculatorScreen`** as `DrawerState` plus a coroutine scope, via `rememberDrawerState`; it need not survive rotation (a closed drawer after rotation is acceptable). The drawer wraps the whole screen so the sheet covers the top bar.
- **Back:** a `BackHandler(enabled = drawerState.isOpen)` closes the drawer; it sits below the bottom sheet's own back handling, which already takes precedence when a sheet is open (the sheet and the drawer are not open together because the drawer's scrim blocks the keypad).
- **Top bar:** a plain `Row` with the hamburger `IconButton` (test tag `menu`, spoken description "Open navigation") and a `Text` with the current mode name, using the existing `mode_*` strings. `ModeSwitcher.kt`, `menu_more`, `mode_switcher` and `ic_more_vert` are deleted; a menu (hamburger) vector drawable is added alongside `ic_history`, in the same style.
- **Test tags:** drawer items keep the tags `mode-standard`, `mode-scientific`, `mode-programmer`, `mode-converter` and the licenses item gets `drawer-licenses`, so existing tests need only an extra `menu` click before them.
- **Group headings** "Calculator" and "Converter" are new strings; a heading is not clickable and is exposed as a heading to accessibility. The Converter heading stays although it holds one entry, because date calculation and currency conversion are planned (docs/roadmap.md); the entry itself is named "Unit converter" (the `mode_converter` string, so the top bar shows it too) to tell it from those later converters.

## Risks / Trade-offs

- [Two touches to switch mode] → accepted, matches upstream; recorded in the proposal.
- [Drawer sheet width on small or landscape windows] → use the toolkit's default sheet width capped to the window; check in landscape and at large font scale.
- [Back handlers in conflict with the bottom sheet] → covered by a test that opens the drawer and presses back with and without a panel open.
- [Existing instrumented tests break] → update them in the same change; on-device runs follow the device-testing notes and are reported as unticked if not run.
