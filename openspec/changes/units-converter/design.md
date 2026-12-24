# Design

## Context

`calc-units` holds only a module marker. Upstream was read at the commit pinned in `NOTICE` (task 1.1); see proposal.md for motivation.

Observed in upstream (`src/CalcManager/UnitConverter.cpp`, `NumberFormattingUtils.cpp`, `src/Calculator.ViewModels/DataLoaders/UnitConverterDataLoader.cs`):

- **Arithmetic is `double`**, not Ratpack: `value*ratio+offset`, or `(value+offset)*ratio` for offset-first pairs.
- **The tables are data in the C# loader.** Non-temperature ratios are `sourceFactor/targetFactor`, computed in double; Temperature has explicit ratio, offset and offset-first for each pair. Units carry an order, source and target flags (some region-dependent) and a whimsical flag. About 150 units; names and abbreviations are resource keys (`UnitName_*`, `UnitAbbreviation_*`) in `src/Calculator/Resources/en-US/Resources.resw`.
- **Entry** (`SendCommand`): 15-digit limit (`MAXIMUMDIGITSALLOWED`), a leading `0` is replaced, one decimal, negate only when the category supports negative values (Temperature, Power, Angle), and a "switched active" flag that makes the next digit start a new value.
- **Result text** (`Calculate`): scientific above 15 whole digits or below 1e-14; otherwise `fixed` with a precision derived from 7 to 15 significant digits (15 decimals when below 1e-6); then trailing zeros are trimmed.
- **Not built by the oracle today:** `UnitConverter.cpp` includes `ppltasks.h` (`concurrency::task`) for currency refresh only; `tools/oracle/shim/ppltasks.h` is empty.
- Grouping and localization are done by the view model upstream, not by the converter.

## Goals / Non-Goals

**Goals:**
- Same conversions, entry behavior and result text as upstream for the non-whimsical, non-currency units, region defaults included.
- Pure Kotlin in `calc-units`; exact string vectors produced by upstream's own converter code.
- A screen built only from existing keys, `KeyTable` and Even tokens.

**Non-Goals:**
- Currency, whimsical units, suggested values (both listed on the roadmap as follow-ups), user-preference serialization (`SaveUserPreferences`).
- Ratpack. Localized unit names.

## Decisions

1. **Port the converter, do not reinvent it.** Alternative: a ratio table with `BigDecimal`. Rejected: rounding and text would differ silently.
2. **`Double` with upstream's operation order.** Ratios are computed `sourceFactor / targetFactor` at load, as upstream does, so the double results are identical.
3. **C++ `fixed` and `scientific` text from the exact binary value.** Use `BigDecimal(double)` with `HALF_EVEN` rounding, not `String.format`, whose rounding differs from glibc. `random-fixed.tsv` already pins this for the calculator; vectors here include tie-like cases.
4. **One generator makes both tables.** `tools/oracle/gen_units.py` parses `UnitConverterDataLoader.cs` and the en-US resources and writes (a) the Kotlin table in `calc-units` and (b) a table file the oracle driver loads. The oracle then checks the converter logic independently; the table itself is checked against upstream's test table by a unit test of the generator output (counts, spot values), and disclosed as derived from one source.
5. **Oracle builds `UnitConverter.cpp`.** Add a minimal `concurrency::task` stand-in to the shim (never used at run time, since no currency loader is passed) and a driver `unit_driver.cpp` with a loader that reads the generated table. Upstream files stay unmodified. If the stand-in proves impractical, fall back to extracting `UnitConverterTest.cpp` expectations and disclose the narrower coverage.
6. **Region is a constructor parameter** (two-letter code, default `US`); the app passes the device country.
7. **Screen state in the existing view-model pattern**, with the switcher gaining a fourth entry (proposal assumption).

## Risks / Trade-offs

- [`Double` text differs from C++ at rounding edges] → decision 3, plus vectors at values near ties and near 1e-6, 1e-14 and 1e15.
- [Table typos] → generated, not typed; generator output compared with the test table counts; vector coverage of every category.
- [Resource key with a trailing space for mmHg upstream] → the key without the space is used; disclosed in the proposal.
- [Four modes crowd the switcher] → check on a narrow window; record missing tokens in `docs/design-system-gaps.md`.
- [English names only] → later localization change.

## Findings while applying

- **Upstream reads uninitialized units.** `UnitConverter`'s constructor never sets `m_fromType` and `m_toType` (`Unit()` leaves the ids indeterminate) and `InitializeSelectedUnits` reads them. Run twice in one process, the second converter inherited the first one's units. The oracle driver builds each converter in zeroed memory (as a fresh process would); the port starts from an empty unit (id -1). Both choose the category's default units.
- **Units are remembered per category.** Leaving a category stores the current from and to units as that category's source and target flags, so coming back restores them (`SetCurrentCategory`). The port keeps this and the vectors cover it.
- **Changing the from unit sets the "switched" flag**, so the next digit starts a new value (`SetCurrentUnitTypes`). Changing the to unit does not.
- **`-0` quirk:** negate before a digit gives `-0`, and a following digit is appended (`-0273`); only a lone `0` is replaced.
- **mmHg name:** the en-US resource value has a trailing space (`Millimeters of mercury `); it is kept as upstream has it.
- **Mutation check (task 2.4):** 42 mutants of the converter, number format, unit table and region flags; 39 killed by the vectors and unit tests, 3 recorded as equivalent: `currentHasDecimal` after a swap (always reset before it is read, since any key but negate clears first), `targetFactor > 0` against `>= 0` (no unit has factor 0), and `< 1e-6` against `<= 1e-6` (at exactly 1e-6 both precisions print `0.000001`). Two mutants that first survived (the half-even tie in scientific text and the Korean Pyeong region codes) got tests of their own.
- **Device run (Xiaomi M2010J19SI, Android 12).** The instrumented suite passes: 41 tests, including 12 converter layout tests and the rotation test. It found two defects the JVM tests could not: a keypad row that drew two swap keys (fixed: one key of double width) and mode labels clipped by the fourth switcher entry (fixed: no check icon, smaller padding, label size capped at 13 sp). MIUI blocks an instrumentation test from starting an activity until "start in background" is allowed for the app; Gradle reinstalls reset that, so the tests were run with `adb install` and `adb shell am instrument`.

