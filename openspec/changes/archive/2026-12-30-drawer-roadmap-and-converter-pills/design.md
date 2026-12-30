# Design

## Context

See `proposal.md` for motivation. All changes live in the `:app` module and use existing `EvenTheme` tokens and Compose Material 3 components without introducing new color literals or dependencies.

## Goals / Non-Goals

**Goals:**
- Surface `Beta` status on Programmer mode in both the navigation drawer and the top bar.
- Surface `Date calculator` and `Currency` as muted, non-clickable `Coming soon` entries in the navigation drawer without altering `AppMode` or `SessionMode`.
- Add a GitHub project link below `Open-source licenses` in the navigation drawer.
- Align the Unit converter's category and unit dropdown triggers with Scientific mode's `ActionChip` pill + `▾` + `DropdownMenu(containerColor = EvenTheme.colors.card)` pattern.

**Non-Goals:**
- Implementing Date calculator or Currency conversion functionality (covered by future planned changes in `docs/roadmap.md`).
- Redesigning Programmer mode's internal controls.

## Decisions

### 1. Drawer and TopBar badges using EvenTheme tokens
- **Decision**: Render `Beta` and `Coming soon` as compact pill badges (`Surface` with `RoundedCornerShape(CalcDimens.ActionChipCorner)` or `50%`, `labelSmall` typography) using `EvenTheme` tokens (`EvenTheme.colors.card` / `EvenTheme.colors.outline` / `EvenTheme.colors.inkMuted`, or `MaterialTheme.colorScheme.secondaryContainer` for `Beta`), with zero hardcoded color literals.
- **Rationale**: Keeps badges visually distinct from mode names while respecting the project's Even Design System token rule.
- **Alternative**: Inline text like `"Programmer (Beta)"` — rejected because a pill badge separates status from the mode name cleanly and scales better alongside `Coming soon`.

### 2. Coming-soon drawer items
- **Decision**: Render `Date calculator` and `Currency` as muted rows (`alpha` / `EvenTheme.colors.inkMuted`) that are non-clickable (no `onClick` handler or `NavigationDrawerItem` clickability disabled) with `Coming soon` trailing badge and clear `contentDescription` (e.g., `"Date calculator, coming soon"`).
- **Rationale**: Keeps `AppMode` strictly limited to active modes and avoids dead-end taps or snackbar noise.

### 3. Project link in drawer
- **Decision**: Place a `NavigationDrawerItem` below `Open-source licenses` with label `"Project on GitHub"` (or `"GitHub"` / `"Source code"`), a small vector drawable GitHub mark (`ic_github.xml`, tinted with `EvenTheme.colors.inkMuted` / `LocalContentColor`), and `LocalUriHandler.current.openUri("https://github.com/svijaykoushik/exact")` (or `Intent.ACTION_VIEW` wrapped safely so missing browser handlers don't crash).
- **Rationale**: Reuses the existing drawer item pattern and `LocalUriHandler` without adding a separate About screen.

### 4. Unit converter dropdown pills
- **Decision**: Replace `TextButton` in `CategoryPicker` and `ConverterField` with `ActionChip` (from `design/CalcKey.kt`, `role = KeyRole.Function`, `selected = open`, `label = "${...} ▾"`) or a shared wrapper matching its `48.dp` min touch target, `ActionChipCorner`, border, and `▾` suffix, and set `DropdownMenu(containerColor = EvenTheme.colors.card)` to match `ScientificKeypad.kt`.
- **Rationale**: Reusing `ActionChip` guarantees visual and tactile consistency (haptics, sound, press ripple, `selected` border) with `Trigonometry ▾` and `ƒunctions ▾`.
- **Risk**: `ConverterField` already sits on `EvenTheme.colors.card`, and `KeyRole.Function` may share a similar surface tone in light or dark theme. → **Mitigation**: Verify `KeyRole.Function` border/container contrast against `EvenTheme.colors.card` in both light and dark themes; if needed, adjust border/role or use `EvenTheme.colors.canvas` / `KeyRole.Operator` so the pill edge stays crisp.

## Risks / Trade-offs

- **Existing UI tests**: `CalculatorFlowTest` / `ConverterFlowTest` may match drawer or converter nodes by text or testTag (`converter-category`, `converter-from-unit`, `converter-to-unit`). → Preserve existing `testTag`s on the pill triggers so existing tests continue to target them cleanly.
