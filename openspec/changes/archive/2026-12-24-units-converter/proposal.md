# Proposal

## Why

`calc-units` is an empty module marker and the app has no converter. Unit conversion is the next planned feature on `docs/roadmap.md` and the first one that needs a second engine beside the calculator; it also needs a screen of its own. Currency is excluded because it needs a network rate source and is a separate change.

## What Changes

- Port the Microsoft unit converter (`UnitConverter.cpp`, `NumberFormattingUtils.cpp` and the unit tables of `UnitConverterDataLoader.cs`, read at the commit pinned in `NOTICE`) to pure Kotlin in `calc-units`: categories, units, conversion ratios and offsets, the entry state (15-digit limit, decimal, backspace, negate where the category allows it, clear), swap, the converted-value text and the region-dependent default units.
- Categories ported: Volume, Length, Weight, Temperature, Energy, Area, Speed, Time, Power, Data, Pressure, Angle. Currency is not ported.
- **Phased port.** This change leaves out two upstream features and records them on the roadmap as follow-ups: the "whimsical" units (Banana, Elephant, Castle and so on, flagged `isWhimsical`) and the suggested-values list (`CalculateSuggested`).
- Add golden vectors by building `UnitConverter.cpp` in the oracle (with a stand-in for `ppltasks`, which only the currency code uses) and driving it with the same unit table; asserted by exact string comparison.
- App: a Converter entry in the mode switcher, a category picker, two unit pickers with value fields, a numeric keypad built from existing keys, swap, and the Even tokens only.
- `app-shell`: modes offered grows from three to four; the converter has no history list and no memory (as upstream).

## Capabilities

### New Capabilities
- `unit-conversion`: the converter engine in `calc-units`: categories, units, conversion, entry handling, result text, rounding and precision as upstream.
- `unit-converter-screen`: the converter screen: category and unit selection, entry, swap, display, accessibility.

### Modified Capabilities
- `app-shell`: "Modes offered" lists a fourth entry, Converter, and says it is remembered like the others.
- `module-boundaries`: "App uses the session API only" now also allows `app` to use the public `calc-units` converter classes.

## Impact

- `calc-units`: new sources and tests (no Android or UI dependency).
- `testdata`, `tools/oracle`: new unit vector files, a generator, and `testdata/README.md` rows.
- `app`: new `units` package, changes to `CalculatorScreen.kt`, `CalculatorViewModel.kt`, `ModeSwitcher.kt`, string resources.
- `NOTICE`, derived-file headers: every ported file keeps the Microsoft copyright and MIT notice.
- `docs/design-system-gaps.md`: tokens the screen needs and the design system lacks. `docs/roadmap.md`: item moves to Done.
- No new dependencies. Currency, dates, whimsical units, suggested values, persistence of converter state across process death, and landscape layouts are out of scope.

## Assumptions

- The converter is a mode in the existing switcher, not a separate navigation destination. This is a product choice, not an upstream fact; change it before apply if you want a separate entry point.
- Upstream was read at the pinned commit (task 1.1). The converter uses `double`, not Ratpack.
- Region comes from the device locale's country; the default is `US`, as upstream's data loader.
- Deviation: upstream looks up the Pressure unit name and abbreviation of mmHg with a trailing space in the resource key (`"UnitName_MillimeterOfMercury "`), which looks like a typo. The port uses the key without the space.
- Unit and category display names are English only; translation follows the existing later-localization change.
