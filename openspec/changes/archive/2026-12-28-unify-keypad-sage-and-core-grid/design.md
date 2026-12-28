# Design

## Context

See [proposal.md](proposal.md) for motivation. All colors in `even-calc` must come from `EvenTheme.colors` or `MaterialTheme.colorScheme` (`openspec/specs/calculator-design-system/spec.md`), and every key role must meet >= 4.5:1 text-on-container contrast in both light (`PaperSurface` `#FFFAF7F2`) and dark (`CharcoalSurface` `#FF1A1816`) themes.

Measured contrast ratios for Even Design System 1.0.0 tokens:
- `scheme.primary` (Sage: `#3E7A5A` light / `#79BC95` dark) with `scheme.onPrimary` (`PaperSurface` / `CharcoalSurface`): **4.75:1** in light mode, **7.96:1** in dark mode — both against the key container and against the screen background.
- `even.terracottaSoft` (previously `Clear`): **1.19:1** (light) and **1.29:1** (dark) against the screen background.
- `scheme.secondary` (Amber, previously `Equals`): **3.14:1** against light background, with `onSecondary` failing 4.5:1 in light mode (requiring a `betterContent()` fallback to `ink`).

## Goals / Non-Goals

**Goals:**
- Reduce keypad chromatic accents to a single Sage (`scheme.primary`) role for `Operator` and `Equals`.
- Neutralize `Clear` and `Memory` to match `Function` (`even.card`, `even.ink`, `even.outline`), removing Amber and Terracotta from the keypad.
- Share the exact 5×4 core grid layout between `StandardKeypad` and `ScientificKeypad` (`numericBlock`), anchored right in wide Scientific mode.

**Non-Goals:**
- Modifying the Even Design System package or adding custom color literals.
- Changing Scientific mode's extra function groups (`Algebra`, `Trig`, `Numbers`), `fixedRow`, or Programmer/Converter key roles (aside from `Clear` and `Memory` inheriting the updated `keyColors()` mapping automatically).

## Decisions

1. **Unify `Operator` and `Equals` on `scheme.primary` / `scheme.onPrimary`**
   - *Rationale:* Sage is the only Even chromatic token that exceeds 4.5:1 both for text-on-container and container-vs-background in light and dark modes. Removing Amber (`Equals`) and Terracotta (`Clear`) eliminates competing hues and removes the `betterContent()` light-amber workaround.
   - *Alternative considered:* Keeping Amber on `Equals` while moving `Operator` to Sage. Rejected per user preference for a single calm accent color across operators and equals.

2. **Map `KeyRole.Clear` and `KeyRole.Memory` to `even.card`, `even.ink`, `even.outline` (identical to `KeyRole.Function`)**
   - *Rationale:* Matching `Clear` (`C`, `CE`, `⌫`) to `Function` (the same token as `%`) keeps the top row visually unified while reserving Sage (`primary`) strictly for the right-hand operator/equals column. Removing `amberSoft` from `Memory` prevents Amber from lingering on memory chips/keys.

3. **Extract or mirror `StandardKeypad`'s 5×4 grid in `ScientificKeypad.numericBlock`**
   - *Rationale:* `StandardKeypad` and `ScientificKeypad`'s `numericBlock` can share a single composable helper (e.g., `CoreKeypadGrid` or calling the same 5×4 layout) so row ordering (`CE/C`, `⌫`, `%`, `÷` ... `±`, `0`, `.`, `=`) and smart `CE/C` toggling cannot drift between modes.
   - *Alternative considered:* Duplicating the 5 rows in `ScientificKeypad`. Sharing a helper is cleaner and avoids divergence.

## Risks / Trade-offs

- **Loss of separate `C` and `CE` buttons in Scientific mode** → Mitigated by using the same smart `CE/C` toggle as Standard mode (`Key.ClearEntry` when `state.canClearEntry` is true, `Key.Clear` otherwise), which is already tested in `app-shell`.
- **Existing tests asserting `Equals != Operator` and Scientific bottom row** → Update `DesignTokensTest` and any affected Scientific UI/Robolectric tests to match the new spec.
