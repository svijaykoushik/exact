# Tasks

## 1. Strings, Icons, and Shared Badge/Pill Helpers

- [x] 1.1 Add string resources for `Beta`, `Coming soon`, `Date calculator`, `Currency`, and the GitHub project link (plus spoken descriptions) in `app/src/main/res/values/strings.xml`, and add the GitHub vector icon drawable (`ic_github.xml`). Verify resources compile with `:app:compileDebugKotlin`.
- [x] 1.2 Add a small reusable badge composable (using `EvenTheme` tokens only) for `Beta` and `Coming soon` pills and verify no color literals are introduced.

## 2. Navigation Drawer & TopBar Updates

- [x] 2.1 Update `NavigationDrawer.kt` to show the `Beta` badge on `Programmer`, add muted non-clickable `Date calculator` (under **Calculator**) and `Currency` (under **Converter**) entries with `Coming soon` badges, and add the GitHub project link (`https://github.com/svijaykoushik/exact`) with `ic_github` below `Open-source licenses`.
- [x] 2.2 Update `TopBar` in `CalculatorScreen.kt` to display the `Beta` badge next to the title when Programmer mode is active.
- [x] 2.3 Add/update Compose UI tests in `CalculatorFlowTest.kt` verifying the Programmer `Beta` badge in drawer and top bar, non-clickable `Date calculator` and `Currency` coming-soon items, and the GitHub project link entry, and run unit + instrumented tests to verify pass.

## 3. Unit Converter Dropdown Pills

- [x] 3.1 Replace the `TextButton` triggers in `CategoryPicker` and `ConverterField` (`ConverterScreen.kt`) with `ActionChip`-style pills bearing the `▾` indicator and `DropdownMenu(containerColor = EvenTheme.colors.card)`, keeping existing `testTag`s and verifying contrast in light and dark themes.
- [x] 3.2 Update/add Compose UI assertions in `ConverterFlowTest.kt` verifying the category and unit pill triggers (`▾` indicator, menu open/selection) and run the converter tests to verify pass.

## 4. Verification

- [x] 4.1 Run `./gradlew check` (including `verifyModuleBoundaries`, `verifyLicenseHeaders`, unit tests) and verify all checks pass.
- [x] 4.2 Run the Compose instrumented tests (`CalculatorFlowTest`, `ConverterFlowTest`) on device/emulator (using the MIUI `adb install` / `am instrument` flow if on MIUI) and verify all tests pass.
