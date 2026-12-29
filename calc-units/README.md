# calc-units

Pure Kotlin/JVM unit converter: a port of the converter of Microsoft Calculator
(`https://github.com/microsoft/calculator`, MIT; see `NOTICE`). No Android or UI dependency.

## Public surface (`io.github.svijaykoushik.exact.calcunits`)

| Class | Purpose |
|---|---|
| `UnitConverter(region = "US")` | One converter. `categories`, `state`, `selectCategory`, `selectFromUnit`, `selectToUnit`, `swap()`, `press(ConverterKey)`. The region (two letters, the device locale's country) decides the default units, as upstream. |
| `ConverterState` | Category, the units of the category, the from and to unit, the from and to text (ungrouped, ASCII digits), `maxDigitsCount` (digits dropped at the 15-digit limit) and `switchedActive`. |
| `ConverterKey` | Digits, decimal, negate, backspace, clear. |

## What is ported

Twelve categories (volume, length, weight, temperature, energy, area, speed, time, power, data, pressure, angle) with the
132 units that are not whimsical; arithmetic in `Double` in upstream's order; result text (fixed or scientific, 6 or 15
significant digits); entry rules (15 digits, `-0` quirk, negate only in temperature, power and angle); swap; units
remembered per category. Not ported: whimsical units, suggested values, currency (see `docs/roadmap.md`).

## Files

| Kotlin | Upstream |
|---|---|
| `UnitConverter.kt` | `src/CalcManager/UnitConverter.cpp` |
| `UnitNumberFormat.kt` | `src/CalcManager/NumberFormattingUtils.cpp` |
| `UnitTable.kt` | generated from `src/Calculator.ViewModels/DataLoaders/UnitConverterDataLoader.cs` and `Resources.resw` by `tools/oracle/gen_units.py` |

## Tests

`./gradlew :calc-units:test` (no credentials, no Android SDK). `UnitVectorsReplayTest` replays `testdata/units-vectors.tsv`
(3663 vectors made by running upstream's `UnitConverter.cpp` on Linux with `tools/oracle/build.sh`), `UnitTableTest`
compares the table with `testdata/units-table.tsv`. `tools/oracle/check.sh` regenerates all three files and fails on any difference.
