# Reference oracle

Builds Microsoft Calculator's own C++ engine on Linux and runs keystroke sequences through it, so
expected results for the Kotlin port come from the upstream code. Needed only to (re)generate or
check the golden vectors in `testdata/`; the normal Gradle build does not use it.

Prerequisites: `git`, `g++` (C++17), `python3`, network access for the first build.

```
tools/oracle/build.sh          # clones upstream at the commit pinned in NOTICE, builds build/oracle/oracle
echo "134 93 133 121" | build/oracle/oracle \
  build/oracle/upstream/src/Calculator/Resources/en-US/CEngineStrings.resw
# -> 7<TAB>4 + 3=<TAB>ok        (ids: Command4=134, CommandADD=93, Command3=133, CommandEQU=121)
```

Protocol: one test case per stdin line (numeric command ids); a new `CalculatorManager` is made and reset for
each case (`Reset` clears memory only through the standard engine, so a shared manager would leak the other
engines' memory into the next case); output per case is `primary TAB expression TAB ok|err` with `\t`, `\n`,
`\\` escaped. With `--callbacks` as the second argument a fourth field gives the display callback counts since
the end of the initial reset: `maxdigits=N binop=N input=N norparen=N parens=N`.

With `--state` as well (any order after the resw path) a last field gives the manager state (see "Manager operations
and the state column" in `testdata/README.md`). `--decimal <c>`, `--thousand <c>` and `--grouping <g>` set the engine's separator strings (default `.`, `,`, `3;0`).
Every case starts with the Ratpack separator reset and allocations zero-filled (see "Separators and locale files" in
`testdata/README.md`). A token of the input line that is not a number is a manager
operation, `Name` or `Name:index` (`testdata/manager-ops.tsv`), applied to the `CalculatorManager`.

Upstream files are never modified. `shim/` holds empty stand-ins for the Windows headers
(`intsafe.h`, `winerror.h`) and a minimal `concurrency::task` in `ppltasks.h`, and the build adds `-include` flags for standard headers
the upstream sources forgot. `UnitConverter.cpp` is built with the `ppltasks` stand-in (it uses `task` for currency
refresh only, which the oracle never runs). The engine uses US-locale separators (`.`, `,`, grouping `3;0`) because upstream defines them
in its Windows resource provider, not in `CEngineStrings.resw`.

## Ratpack-level oracle

`build.sh` also builds `build/oracle/oracle-ratpack` from `ratpack_driver.cpp`: it exposes single
functions of `src/CalcManager/Ratpack` (numbers, rationals, conversions, strings) and the constants
they keep. `oracle-ratpack "<radix>/<precision>,..."` first applies those `ChangeConstants` calls, then
reads `op TAB radix TAB precision TAB operands...` lines on stdin and prints one result per line
(`S:E:L0,L1,...` numbers, `num|num` rationals, `throw:0x<code>` for calculation errors, `null` for
nothing). The vector generators run it in chunks with a timeout and stop, naming the request, if it
hangs or crashes; nothing is skipped silently.

## Unit-converter oracle

`build.sh` also builds `build/oracle/oracle-units` from `unit_driver.cpp`: upstream's `UnitConverter.cpp`, unchanged,
with a data loader that reads a unit table written by `gen_units.py` for one region (`build/oracle/units-tables/<region>.tsv`).
`oracle-units <table>` reads one scenario per line (steps `cat:<id>`, `from:<id>`, `to:<id>`, `k:<command>`, `swap`) and prints
the final state (see the header of `unit_driver.cpp`). The suggested-values callback is received and ignored. The table is
derived from upstream's `UnitConverterDataLoader.cs` and the en-US resources, so the converter logic is checked
independently of the Kotlin port while the unit data has one source.

## Scripts

| Script | Purpose |
|---|---|
| `build.sh` | build the oracle at the commit pinned in `NOTICE` |
| `gen_units.py` | upstream unit tables to the oracle's table form, per region (and the Kotlin table, added with the engine) |
| `gen_units_vectors.py` | `testdata/units-table.tsv` and `testdata/units-vectors.tsv` by running `oracle-units` |
| `gen_commands.py` | `testdata/commands.tsv` from upstream `Command.h` |
| `extract_upstream.py` | `testdata/upstream-manager*.tsv` from upstream `CalculatorManagerTest.cpp` |
| `generate.py` | `testdata/oracle-generated.tsv` from the curated case list inside the script |
| `rpvectors.py`, `gen_ratpack.py` | `testdata/ratpack-*.tsv` (families `numprim`, `conv`, `rat`, `text`, `const`, `exp`, `trig`, `hyp`, `fact`, `logic`) from `oracle-ratpack` |
| `gen_ratconst.py` | `RatConstTable.kt` (the precomputed constants) from upstream `ratconst.h` |
| `gen_engine.py` | `testdata/engine-*.tsv`: seeded key sequences per mode with callback counts, plus a shuffled-order check |
| `gen_commandsk.py` | `Commands.kt` (the `IDC_*` and `Command` ids) from upstream `CCommand.h` and `commands.tsv` |
| `gen_enginestrings.py` | `EngineStrings.kt` (the en-US engine strings and `SIDS_*` keys) from `EngineStrings.h` and `CEngineStrings.resw` |
| `fixed_helper.cpp`, `gen_randomfixed.py` | `testdata/random-fixed.tsv`: doubles printed by the C++ runtime as the random command does |
| `mutate_engine.py` | mutation check of the engine flags and conditionals (or, with `MUTATE_TARGET=manager`, of the manager's memory and history code, `locale` of localization and paste, `session` of `CalculatorSession`) against the replays, in a copy of the project |
| `gen_managerops.py` | `testdata/manager-ops.tsv` from `CalculatorManager.h` |
| `gen_locale.py` | `testdata/engine-locale-*.tsv`: the engine with four separator triples (`--decimal`, `--thousand`, `--grouping`) |
| `extract_paste.py` | `testdata/paste-upstream.tsv` from upstream's `CopyPasteManagerTests.cs` (nothing is run) |
| `gen_pastecases.py` | `testdata/paste-cases.tsv`, paste cases derived by hand with their rules |
| `gen_memhist.py` | `testdata/memory-history.tsv`: curated and seeded random memory and history sequences with the manager state |
| `gen_session.py` | `testdata/session-vectors.tsv` and `testdata/session-programmer-vectors.tsv`: selects the vectors the session facade can run and records the oracle's result for them, started the way the view model starts a mode; the programmer file also records the radix renderings (oracle option `--radix`, which appends `radix=` to the state field: `GetResultForRadix` for 16, 10, 8 and 2 grouped, and 2 ungrouped, precision 64) |
| `replay.py` | replays the extracted upstream vectors through the oracle, exact comparison |
| `check.sh` | rebuild, regenerate everything, diff against `testdata/`, replay; non-zero on any difference |

The scripts use only the Python standard library. Format of the vector files: `testdata/README.md`.
