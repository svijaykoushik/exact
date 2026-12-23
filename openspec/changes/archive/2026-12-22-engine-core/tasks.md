## 1. Generated inputs

- [x] 1.1 Generate `Commands.kt` (command and `IDC_*` ids) from `testdata/commands.tsv` and upstream `CCommand.h` with a committed script; `check.sh` regenerates it and fails on a difference
- [x] 1.2 Generate `EngineStrings.kt` (en-US table, separators, grouping) from `CEngineStrings.resw` with a committed script; `check.sh` regenerates and compares

## 2. Oracle and vector tooling (done first, so every later task can replay)

- [x] 2.1 Add the `--callbacks` flag to `tools/oracle/driver.cpp` (fourth field with callback counts; default output byte-identical) and the optional trailing column to `vectorfile.py` and the Kotlin vector reader; existing vector files and `check.sh` still pass unchanged
- [x] 2.2 Write `tools/oracle/gen_engine.py`: seeded random and curated sequences per mode, prefix expansion, `engine-<mode>.tsv` and `engine-long.tsv` within the budget in design.md, oracle failures named not skipped, shuffled-order verification pass; generate the files and confirm regeneration is byte-identical
- [x] 2.3 Add `CommittedVectorsAccountingTest` and the engine replay harness (`EngineReplay` with first-failing-prefix report, tested with fake engines, and `engine-replay-exclusions.tsv`); the recording `CalcDisplay` is created with the `CalcDisplay` interface in task 4.1 and wired into the manager replay in 5.4 and 6.1, and the replay tests list the vector files they cover as each task makes them pass

## 3. Rational layer

- [x] 3.1 Port `Number`, `Rational` and `RationalMath` (including `ToString`, `ToUInt64_t`, and the functions built on the Ratpack port) with Microsoft headers; port `RationalTest.cpp` expectations as unit tests with source line comments
- [x] 3.2 Port `CalcInput` and `CalcUtils`; port `CalcInputTest.cpp` expectations as unit tests; entry-limit scenarios of `calculator-input` pass

## 4. Expression text

- [x] 4.1 Port `ExpressionCommand` (operand, unary, binary and parenthesis commands) and `CHistoryCollector` (tokens, expression text, operand indices, history-line completion calling the optional history sink); unit tests for token output on hand-written sequences taken from the oracle

## 5. Engine

- [x] 5.1 Port `calc.cpp`, `sciset.cpp` and `scidisp.cpp`: constructor flags, chop numbers, max digits, radix and word size, `DisplayNum`, digit grouping, `IsNumberInvalid`, `TruncateNumForIntMath`
- [x] 5.2 Port `scifunc.cpp` and `scioper.cpp`: `SciCalcFunctions`, `DoOperation`, `DisplayError` and the error messages
- [x] 5.3 Port `scicomm.cpp`: `ProcessCommand`, `ProcessCommandWorker` for every command id, precedence resolution, repetition, parentheses, memory commands, `CheckAndAddLastBinOpToHistory`, operator names, random number with the injectable source; port `CalcEngineTests.cpp` expectations; no branch left unported (any exception is recorded in design.md and tasks.md)
- [x] 5.4 Replay the standard-mode part of `upstream-manager.tsv`, `oracle-generated.tsv` and `engine-basic.tsv` with zero differences

## 6. Manager

- [x] 6.1 Port `CalculatorManager` (modes, per-mode engines sharing one `RatContext`, `SendCommand` including inverse rewriting and the exponential toggle, `Reset`, display callbacks); scientific and programmer vectors of both existing files and `engine-scientific.tsv`, `engine-programmer.tsv` replay with zero differences
- [x] 6.2 Replay all vectors in file order and in reversed order, and the long vectors; accounting test passes with only the one listed exclusion

## 7. Verification and documentation

- [x] 7.1 Random-source test: injected sources, and the double to fixed-text conversion checked against a C++ `printf`-based helper for a fixed set of doubles
- [x] 7.2 Mutation checks on the engine flags and main conditionals (decision 12); each mutant either fails a replay or is recorded as equivalent or unreachable in design.md
- [x] 7.3 License header check covers the new files; update `NOTICE`, `testdata/README.md`, `tools/oracle/README.md`, and the module README for the engine package
- [x] 7.4 Full verification: `tools/oracle/check.sh`, `./gradlew clean build`, rebuild the oracle after the clean, measure vector size and test time against the budget in design.md, and report results and any deliberate exclusions
