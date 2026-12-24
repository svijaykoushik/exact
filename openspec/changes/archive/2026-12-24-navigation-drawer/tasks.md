# Tasks

## 1. Drawer building blocks

- [x] 1.1 Confirm the Material 3 drawer imports (`ModalNavigationDrawer`, `ModalDrawerSheet`, `NavigationDrawerItem`) resolve; the Even Design System has no drawer component, so its color tokens are applied to the drawer's colors. Verify with `./gradlew :app:compileDebugKotlin`.
- [x] 1.2 Add the menu (hamburger) vector drawable beside `ic_history` and the strings for the menu button, the Calculator and Converter headings and the drawer; remove `menu_more`, `mode_switcher` and `ic_more_vert`. Verify with `./gradlew :app:lintDebug` showing no unused or missing resource.

## 2. Navigation drawer UI

- [x] 2.1 Replace `design/ModeSwitcher.kt` with a drawer composable listing the modes under the two headings with the selected mode marked, the licenses entry below a divider, spoken descriptions, and the tags `mode-*` and `drawer-licenses`; container, item and scrim colors from `EvenTheme` tokens, no color literals. Verify with a Compose UI test that the four modes and licenses entry exist and only the current mode is selected.
- [x] 2.2 Rewrite `TopBar` and wrap `CalculatorScreen` in the drawer: hamburger (tag `menu`) plus current mode name, remove the `overflow` state and dropdown, close on mode or licenses choice, `BackHandler` that closes an open drawer, edge-swipe opening off. Verify by `./gradlew :app:assembleDebug` and a Compose UI test for pick-a-mode, scrim dismiss and back-closes-drawer, with and without a history or memory sheet open.
- [x] 2.3 Update `AppMode.kt` documentation comment and any remaining references to the mode switcher. Verify with `grep -rn "ModeSwitcher\|menu_more\|overflow" app/src` showing no leftover references.

## 3. Tests and integration

- [x] 3.1 Update `CalculatorFlowTest` and `ConverterFlowTest` to open the drawer (`menu` tag) before clicking `mode-*`, and replace `overflowMenuOpensLicenses` with a drawer-licenses test. Verify the instrumented tests compile with `./gradlew :app:compileDebugAndroidTestKotlin`.
- [x] 3.2 Run the app tests on a device following the device-testing notes (ask before installing). Verify the flow tests pass; if no device is available, leave this task unticked and report it.
- [x] 3.3 Check the drawer at a wide window (840 dp, history panel still docked), in landscape and at a large font scale. Verify by screenshots or an instrumented test; leave unticked if not run.
- [x] 3.4 Run `openspec validate navigation-drawer --strict` and the license verification task. Verify both succeed.

## Workflow follow-up

- Sync the delta into `openspec/specs/app-shell` and archive the change after review.
