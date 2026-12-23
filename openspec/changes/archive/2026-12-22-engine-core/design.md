# Design

## Context

Archived: `ratpack-numbers` and `ratpack-functions` (`RpRat`, `RatContext`, `RatArith`, `RatText`, `RatExp`, `RatTrig`, `RatHyp`, `RatFact`, `RatLogic`), `test-oracle-and-vectors` (the manager oracle `build/oracle/oracle`, `testdata/upstream-manager.tsv` with 163 cases and one listed exclusion, `testdata/oracle-generated.tsv` with 269 curated cases, `commands.tsv`). See proposal.md for scope and why.

Upstream files to port (`build/oracle/upstream/src/CalcManager`, pinned commit in `NOTICE`):

| File | Lines | Holds |
|---|---|---|
| `CEngine/scicomm.cpp` | 1,162 | `ProcessCommand`, `ProcessCommandWorker` (the state machine), `ResolveHighestPrecedenceOperation`, `CheckAndAddLastBinOpToHistory`, `DisplayAnnounceBinaryOperator`, operator and unary name strings, `GetStringForDisplay`, `GenerateRandomNumber` |
| `CEngine/scidisp.cpp` | 384 | `DisplayNum`, `TruncateNumForIntMath`, `IsNumberInvalid`, digit grouping |
| `CEngine/scifunc.cpp` | 305 | `SciCalcFunctions`, `DisplayError` |
| `CEngine/scioper.cpp` | 175 | `DoOperation` |
| `CEngine/sciset.cpp` | 186 | radix and word size, `UpdateMaxIntDigits`, `BaseOrPrecisionChanged`, bit toggling |
| `CEngine/calc.cpp` | 214 | constructor, strings, chop numbers, persisted memory value, `SettingsChanged` |
| `CEngine/CalcInput.cpp`, `CalcUtils.cpp`, `Number.cpp`, `Rational.cpp`, `RationalMath.cpp` | 1,360 | number entry, op classification, the `Rational` wrapper and the functions built on it |
| `CEngine/History.cpp`, `ExpressionCommand.cpp` | 810 | the collector that builds expression tokens and the command objects it creates |
| `CalculatorManager.cpp` | 608 | mode switching, `SendCommand`, display callbacks (memory-list and history-list parts excluded) |
| `Header Files/*.h`, `Command.h`, `CCommand.h`, `EngineStrings.h` | ~1,000 | constants, ids, interfaces |

Facts found while planning, from reading source and running the oracle:

- One `CCalcEngine` serves all modes. The constructor flags are the only difference: standard `(precedence=false, integerMode=false)`, scientific `(true, false)`, programmer `(true, true)`. The manager keeps one engine per mode and switches by sending `IDC_DEC` and `IDC_CLEAR` and setting precision (16, 32, 64).
- The Ratpack constants (`ChangeConstants`) are process-global upstream; each engine calls `ChangeConstants(radix, precision)` when its radix or precision changes. In Kotlin the constants live in a `RatContext`. I probed the oracle with 19 cases run alone and then in five shuffled orders (one process each): all identical, so case order does not leak through the global state for these cases. design.md decision 2 keeps that checkable.
- The memory commands (`IDC_STORE`, `IDC_RECALL`, `IDC_MPLUS`, `IDC_MMINUS`, `IDC_MCLEAR`) are processed by the engine itself with one `m_memoryValue`; the manager's memory list (`MemorizeNumber` and friends) is a separate API that `SendCommand` never calls. `3 MS 5 + MR =` gives `8`, expression `5 + 3=`.
- `IDC_RAND` seeds `std::mt19937` from `std::random_device`; it is skipped in integer mode.
- The oracle driver prints only primary text, expression text and error flag. `ICalcDisplay` also has `SetParenthesisNumber`, `MaxDigitsReached`, `BinaryOperatorReceived`, `InputChanged`, `OnNoRightParenAdded`; the driver ignores them.
- All characters the engine produces are in the BMP (`×`, `÷`, `√`, subscript digits), so UTF-16 `String` is a faithful stand-in for `wchar_t` strings.

## Goals / Non-Goals

**Goals**
- A line-for-line structural port, so the flag updates in `ProcessCommandWorker` can be compared with upstream by reading.
- Same observable output as upstream for every keystroke prefix in all three modes: primary, expression, error flag, callback counts.
- Engine usable from any caller through a plain Kotlin interface, with no Android types.

**Non-Goals**
- History list, memory list, serialization, localization (proposal.md lists them).
- Changing any ported behaviour, including upstream quirks. Where a quirk matters it gets a vector and a note here.
- A new public API design for the UI; `calculation-manager` mirrors the upstream manager because the UI changes will wrap it in a ViewModel.

## Decisions

1. **Package and files.** `com.even.calculator.calccore.engine`, `internal` classes with a small public facade: `Commands.kt` (generated ids), `EngineStrings.kt` (generated en-US table), `Rational.kt` and `RationalMath.kt`, `CalcInput.kt`, `ExpressionCommands.kt`, `HistoryCollector.kt`, `CalcEngine.kt` (state and the entry points), `EngineCommand.kt` (`ProcessCommandWorker`), `EngineDisplay.kt`, `EngineFunctions.kt` (`SciCalcFunctions`, `DoOperation`), `EngineSettings.kt` (`sciset.cpp`), `CalculatorManager.kt`. Splitting the one C++ class across files mirrors upstream's own split. Alternative, one 3,000-line file: rejected, unreviewable.

2. **One `RatContext` shared by the engines of a manager.** Upstream's constants are global, so every engine sees the same ones. Each Kotlin `CalculatorManager` owns one context and passes it to its engines; tests build one manager per vector. A separate context per engine would differ from upstream after the growth branch ran in another mode. To keep that checked, the engine generator includes a verification pass that replays a shuffled copy of its vectors in a fresh oracle process and fails if any answer changes (order independence), and the manager vectors are replayed in both file order and reversed order.

3. **`Rational` stays thin.** Upstream `Rational` is a pair of `Number`s with operators that call `addrat` etc. at `RATIONAL_PRECISION` (128) and `RATIONAL_BASE` (10) through the global context. Kotlin: `Rational` is an immutable pair of `RpNumber` (an `RpRat` view), operators take the context through `RationalMath`/`RationalOps(ctx)` rather than a hidden global; the numeric work stays in `RatArith`. Alternative, reuse `RpRat` directly: rejected because upstream `Rational` constructors (from `Number`, from `uint64`, from `PRAT`) and `ToString`/`ToUInt64_t` define behaviours that need their own tests.

4. **Display interface.** `interface CalcDisplay` mirrors `ICalcDisplay`, with the tokens as `List<Pair<String, Int>>` and commands as a read-only list. `IHistoryDisplay` is a one-method interface `addToHistory(tokens, commands, resultText): Int`; the manager passes `null` (no history), which is what upstream does for programmer mode. A recording `CalcDisplay` implementation in test sources produces the callback counts.

5. **Command ids and strings are generated.** `Commands.kt` comes from `testdata/commands.tsv` (itself generated from `Command.h`) plus the `IDC_*` constants in `CCommand.h`; `EngineStrings.kt` from `src/Calculator/Resources/en-US/CEngineStrings.resw`. Both by committed scripts that `check.sh` re-runs and compares, the way `RatConstTable.kt` is. En-US separators are `.`, `,` and grouping `3;0` as the oracle uses.

6. **Random source.** `CalcEngine` takes `randomSource: () -> Double` with a default that uses `java.util.Random`/`SplittableRandom`; the spec scenario injects `{ 0.25 }`. `fixed << setprecision(n)` is reproduced with `BigDecimal.setScale(n, RoundingMode.HALF_EVEN)` on the double's exact value (C++ prints the exact binary value rounded, not the shortest decimal) and the result goes through `RatText.stringToRat`. `BigDecimal` is used only for this one conversion, because it is the only place upstream converts a binary double; everything else stays in Ratpack. A unit test pins several doubles against the oracle's `printf` equivalent via a tiny C++ helper run in `check.sh`.

7. **Unsupported inputs fail loudly.** A command id the engine has no case for is handled exactly as upstream handles it (upstream's `ProcessCommandWorker` ends in `HandleErrorCommand` or ignores some ids); nothing is rejected that upstream accepts. If a branch cannot be ported this change, the port throws `UnsupportedOperationException` naming the id, and the task list says so. At the time of writing no such branch is known.

8. **Engine vectors are prefix vectors with callback counts.** A new generator `tools/oracle/gen_engine.py` builds sequences per mode from key alphabets (digits weighted high, operators, functions, mode-specific keys), with a recorded seed, runs every prefix through the oracle (`--callbacks` flag, see below) and writes `testdata/engine-<mode>.tsv`. A failure names the shortest failing prefix because prefixes are separate vectors. Sequence lengths and counts are fixed so the files stay within budget: about 600 sequences per mode, length up to 14 (prefix vectors store the whole command list, so size grows with the square of the length). Longer sequences (up to 40 keys, final state only) go to `engine-long.tsv`, about 300 per mode. Budget: new vector files ≤ 6 MB in total, repository `testdata` ≤ 12 MB, `:calc-core:test` ≤ 45 s on this machine. Alternative, one vector per sequence with a per-step expected list: rejected because it changes the vector format more than the one optional column below.

9. **Callback counts through an optional trailing column.** `driver.cpp` gains `--callbacks` (default off, so the default output and all existing vectors are unchanged). Its fourth output field is `maxdigits=N binop=N input=N parens=N` with counts since the case began and the last parenthesis count; `no-right-paren` is included as `norparen=N`. `vectorfile.py` and the Kotlin vector reader accept an optional column declared in the `# columns:` header line. Engine vector files declare it; older files do not.

10. **Existing manager vectors.** `upstream-manager.tsv` and `oracle-generated.tsv` are replayed whole (all modes) through the Kotlin manager. `CommittedVectorsAccountingTest` asserts that every case id is either replayed or listed in `upstream-manager-exclusions.tsv` (one entry today). The extractor takes only command-array calls of `CalculatorManagerTest`, so tests of the manager's memory-list and history APIs are not in these files; the exclusions file records only line 708.

11. **Upstream engine unit tests.** `CalcInputTest.cpp` (371 lines), `RationalTest.cpp` (276) and `CalcEngineTests.cpp` (358) test internals (`CalcInput`, `Rational`, private engine methods). They are ported as Kotlin unit tests with the upstream expectations kept and a source-line comment on each test, not as vectors. Cases that need Windows-only helpers are listed in a note in the test file.

12. **Mutation checks.** For each of `m_bRecord`, `m_bChangeOp`, `m_bNoPrevEqu`, `m_bSetCalcState`, `m_nLastCom`, `m_nPrevOpCode`, `m_nTempCom`, `m_bInv`: mutate each assignment and the main conditionals in `ProcessCommandWorker`, and show that a replay fails; survivors are documented the way `ratpack-numbers` did.

### Findings during implementation

- **The oracle needs a fresh manager per case.** The first run of the order-independence pass of `gen_engine.py` failed: `RECALL` in programmer mode returned a value stored by an earlier case. `CalculatorManager::Reset` clears memory only through the current (standard) engine, so a long-lived manager keeps the scientific and programmer engines' memory value. `driver.cpp` now creates a new `CalculatorManager` for every case. All 163 + 269 existing vectors regenerate identically. The Kotlin replay likewise builds a new manager per vector. The port keeps upstream's `Reset` behaviour for a long-lived manager (it is the user-visible behaviour of the app), and a unit test pins it.
- **Callback counts start after the initial reset**, because `Reset` itself notifies. The specs say "since the initial reset".
- **Process globals become per-manager state.** Besides the Ratpack constants, upstream keeps `gldPrevious` (what `DisplayNum` last displayed, a function-level static in `scidisp.cpp`) and the engine string table (`s_engineStrings`) in globals. The port keeps them in `EngineShared`, one per `CalculatorManager`, next to the `RatContext`. Different managers in one process share them upstream but not here; the oracle makes a new manager per case yet keeps one process, and the 12 replays (file order and reversed) agree with it, so no vector depends on the difference.
- **An uninitialized member is initialized.** `m_decimalSeparator` is read in `SettingsChanged` before it is ever set (undefined behaviour upstream). The port starts it at NUL, which differs from `.` as any real garbage value almost certainly does, so the first `SettingsChanged` takes the "decimal symbol changed" path, as upstream does in practice.
- **`TruncateEquationSzFromIch` never truncates commands.** Its condition `minIdx != -1 || curTokenId < minIdx` starts with `minIdx = -1` and so is never true; the port keeps the (dead) behaviour and truncates only the tokens, with the `E_BOUNDS` error for an out-of-range index (a negative index is an unsigned giant upstream).
- **`COpndCommand::GetToken` with a leading decimal point** erases `i - 1` characters with an unsigned `i - 1`, which for `i == 0` is everything; the port reproduces that (a unit test pins the plain cases).
- **No history sink and no memory list yet.** The manager passes no `HistoryDisplay` to its engines (upstream passes a `CalculatorHistory` to the standard and scientific ones and none to the programmer one). Completing an equation therefore does not call `OnHistoryItemAdded`, which no vector counts. The manager's memory-list API and its display strings come with `history-memory`; `Reset` still clears the engine's single memory value as upstream does.
- **Test time and sizes.** `:calc-core:test` takes about 53 s on this machine (46 s before the `keys-*` vectors and the extra unit tests; the budget was 45 s, so it is over by about 8 s) (12 cores) with the replays split into 12 classes that Gradle runs in up to 6 parallel JVMs; the two scientific and programmer files take about 25 s each in one JVM. testdata is 7.5 MB (the engine vector files are 2.4 MB; oracle-generated.tsv grew to 76 KB). The 45 s budget is met only with the parallel forks; the single-JVM sequential time is about 75 s.
- **By-reference arguments are aliases.** Upstream `SciCalcFunctions(const Rational& rat, ...)` is only called with `m_currentVal`, and the `IDC_DEGREES` case calls `ProcessCommand(IDC_INV)`, which (as `m_bRecord` is on) loads the typed number into `m_currentVal`, so `rat` changes under it. The first port copied the value and gave 0 for `12.5 degrees`; the vectors for keys the random sequences never press (`CommandDegrees`, found by listing commands no vector uses) caught it, and the port re-reads `currentVal` after the `IDC_INV`. Lesson: the coverage list of commands matters as much as the replay: `generate.py` now has curated groups `keys-*` for every command that `gen_engine.py` does not press (chop, complement, degrees, set-result, all bit-edit positions).
- **Mutation check result (task 7.2, `tools/oracle/mutate_engine.py`).** 80 mutants of the state flags and conditionals of the engine (flips, removed assignments, negated or swapped conditions on `bRecord`, `bChangeOp`, `bNoPrevEqu`, `bSetCalcState`, `nLastCom`, `nPrevOpCode`, `nTempCom`, `bInv`) were run against the replays and unit tests. The first run killed 62 and left 18. The survivors pointed at keys no vector pressed or sequences the random alphabets did not reach: `CommandDegrees`, `CommandSET_RESULT`, `CommandCHOP`, `CommandCOM`, the 64 bit-edit keys, `INV` followed by pi or e, and a closing parenthesis followed by a changed operator. One of them was a real defect (see "By-reference arguments are aliases"). Curated vector groups `keys-*` were added to `generate.py` (oracle-generated.tsv grew from 269 to 496 vectors) and tests for the random key and the display snapshot to the unit tests; a re-run of the survivors killed 11 more. **Seven mutants survive, all argued to be equivalent** (they cannot change a displayed value, expression or callback count):
  - `CalcEngineCommands.kt:301` (`if (!bChangeOp)` before `checkAndAddLastBinOpToHistory(false)` in CLEAR): the history line is cleared two statements later (`clearHistoryLine("")`) and the call with `false` makes no display callback.
  - `:311`, `:312`, `:315` (`nTempCom = 0`, `nLastCom = 0`, `bNoPrevEqu = true` in CLEAR): the next non-GUI command overwrites `nLastCom` from `nTempCom` before reading it, no code compares either value with 0 or CLEAR, and `bNoPrevEqu` only matters while `nOpCode != 0`, which CLEAR also resets; the next binary operator sets it again.
  - `:350` (`nTempCom = nLastCom` before the automatic `)` of an equals): the only read of the value is `if (isBinOpCode(nLastCom)) currentVal = lastVal`, and after a binary operator `currentVal` and `lastVal` already hold the same number.
  - `:406` (`bRecord = false` in the word-size command): unreachable; the "toggle record" block at the top of `processCommandWorker` has already cleared `bRecord` for these commands, so upstream's `if (m_bRecord)` there is dead code, kept for fidelity.
  The script prints every mutant and the survivors, so the run can be repeated (`python3 tools/oracle/mutate_engine.py <scratch dir>`, about 35 s per mutant; `MUTATE_ONLY=file:line,...` re-checks single lines).
- **The derived-package header check.** `verifyLicenseHeaders` now also fails for any main source file in the `ratpack` and `engine` packages that lacks the derived-from marker.
- `gen_engine.py` currently produces 3,818 / 3,773 / 3,762 prefix vectors (basic / scientific / programmer) and 450 long vectors, 2.4 MB in total, in about 100 s; the sequence counts can be raised within the budget once the replay time is known.

## Risks / Trade-offs

- [One missed flag assignment shows up only after unusual key orders] → prefix vectors over random sequences in all modes, plus mutation checks (decision 12).
- [Oracle global-state leakage makes vectors order dependent] → shuffled-order verification in the generator (decision 2); if a leak is found, the generator runs each chunk in a fresh process and the port gets a matching reset, which is then a design change recorded here.
- [Floating point in `GenerateRandomNumber` differs between C++ and the JVM] → only the injected-source path is tested for the final text; the double → fixed text conversion is checked against C++ output for a set of doubles (decision 6).
- [Vector budget] → fixed numbers in decision 8; measured in the final task and reported.
- [The port is large (~5,500 lines); review is hard] → tasks are ordered so each step is replayed against the oracle before the next; structural fidelity (decision 1) lets reviewers diff against upstream.
- [Callbacks are asserted by counts, not order] → counts catch a missed or extra notification; their order is not asserted. This is a known gap and is stated in the spec only as "counts".

## Migration Plan

Additive: new package, new test data, one optional vector column, one optional driver flag. No existing file changes behaviour. Rollback is deleting the package and the new vector files.

## Open Questions

- Whether `engine-long.tsv` (final-state only) is worth its size once prefix vectors exist; decided by measuring how many mutants only the long vectors catch.
