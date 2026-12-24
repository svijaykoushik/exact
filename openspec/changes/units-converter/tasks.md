# Tasks

## 1. Source and oracle

- [x] 1.1 Clone upstream at the commit pinned in `NOTICE` (oracle build script) and read `UnitConverter.cpp`, `UnitConverterDataLoader.cs` and `UnitConverterTest.cpp`; record the real category list, unit list, number type and text rules in `design.md` and correct any spec text that differs. Verify: `design.md` has no "unverified" statement left about them and `openspec validate units-converter --strict` passes
- [x] 1.2 Extend the oracle: `concurrency::task` stand-in in `tools/oracle/shim/ppltasks.h`, `unit_driver.cpp` with a table-reading loader, `build.sh` builds it, and `gen_units.py` writes the oracle form of the unit table (per region) from the upstream loader and resources (the Kotlin form is added in 2.1). Verify: `build.sh` succeeds with the upstream tree unmodified, the generator output is byte-identical on a second run, and `tools/oracle/check.sh` passes
- [x] 1.3 Add a vector generator (`gen_units_vectors.py`) and `testdata/units-*.tsv` with provenance per row and rows in `testdata/README.md`. Verify: a row count and a count per category are printed and every category has rows including edge values

## 2. Engine (calc-units)

- [x] 2.1 Add the Kotlin output to `gen_units.py` (flag expressions kept as expressions, ratios computed at load) and generate categories, units and ratios/offsets as Kotlin data with Microsoft headers; `NOTICE` updated if needed. Verify: unit test lists every category and unit against the table recorded in 1.1, and the derived-file header check passes
- [x] 2.2 Conversion and result text per upstream rules. Verify: the vectors of 1.3 replay with exact string equality in `:calc-units:test`
- [x] 2.3 Region defaults and the entry state: digits, one decimal separator, sign, backspace, clear, max length, swap, unit change. Verify: unit tests for each scenario of `unit-conversion` pass, including region defaults, second separator, digit limit, negate, swap, digit after swap and same unit
- [x] 2.4 Mutation check on ratios, offsets, swap and entry limits. Verify: each mutant fails a test or is recorded as equivalent

## 3. App screen

- [x] 3.1 `units` package: category control, unit pickers, fields, swap, keypad from `CalcKey`/`KeyTable`; missing tokens added to `CalcTokens` and `docs/design-system-gaps.md`. Verify: the screen compiles and a preview or Compose test shows the default state
- [x] 3.2 Wire the state holder, the fourth switcher entry, mode and selection memory, hidden history and memory controls. Verify: Compose tests for open, type, category change, unit change, swap, rotation and "no history or memory controls"
- [x] 3.3 Strings and accessibility: descriptions for every control, field announcement of value and unit. Verify: Compose tests read the semantics; contrast of fields in light and dark checked as for the existing tokens

## 4. Integration

- [x] 4.1 Update `README.md`, `calc-units` README (create if absent) and `docs/roadmap.md` (move the item to Done; add `units-whimsical-and-suggestions` as a planned follow-up). Verify: the commands documented run as written
- [x] 4.2 `./gradlew clean build` with credentials passed at build time only, `tools/oracle/check.sh`, `openspec validate units-converter --strict`. Verify: all pass; report results
- [ ] 4.3 On the test phone: four-entry switcher on a narrow window, keypad entry, rotation, TalkBack on the fields. Leave unticked and report if not run on a device
