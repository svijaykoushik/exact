# Design

## Context

See proposal.md for motivation. The reconnaissance report listed "can Microsoft's C++ engine be built and driven on Linux" as unverified. It was probed in a scratch directory (upstream commit `e6b8a4e9…`, g++ 11.4, `-std=c++17`, no CMake):

- Observed: the 12 `CEngine/*.cpp` and 12 `Ratpack/*.cpp` files plus `CalculatorManager.cpp` and `ExpressionCommand.cpp` compile without changes; `CalculatorHistory.cpp`, `NumberFormattingUtils.cpp` and `Ratpack/support.cpp` need the shims below.
- Observed: `Ratpack/support.cpp` needs `<cmath>` (`log2`), `CalculatorHistory.cpp` needs `<string>`/`<string_view>`, and `NumberFormattingUtils.cpp` includes `pch.h`, which includes the Windows-only `intsafe.h`, `ppltasks.h`, `winerror.h`. Forced includes (`-include`) and empty shim headers outside the upstream tree resolved all three.
- Observed: `UnitConverter.cpp` needs `concurrency::` from `ppltasks.h`. It is only used for currency, so it is left out. Unit conversion is a later change.
- Observed: a 60-line driver implementing `ICalcDisplay` and `IResourceProvider` linked against these objects. `4 + 3 =` gave `7` / `4 + 3=` and `1 ÷ 3 =` gave `0.3333333333333333`. Both agree with upstream expectations (the second by the report, the first by the upstream test).
- Observed: upstream's own `CalculatorManagerTest` cannot run here: it uses the Windows TAEF macros, and its resource provider uses a WinRT `ResourceLoader`. It has 164 `TestDriver::Test(...)` calls, 163 of them with `Command name[] = {...}` arrays, so extraction by script is plausible.
- Result (task 3.2, upstream `e6b8a4e9`, g++ 11.4): of the 164 `TestDriver::Test` calls, 163 were extracted and all 163 match the oracle exactly (primary and expression text). One call is excluded: `CalculatorManagerTestNestedImplicitMultiplication` call 6 uses `cleanup=false` and depends on the state left by the previous case. Upstream's tests do not assert the error flag, so extracted vectors carry `@` (not asserted) there.
- Not verified: sanitizer cleanliness, and any behaviour that upstream's tests do not cover but that differs between Linux's 32-bit and Windows' 16-bit `wchar_t`.
- Assumption: the engine's `sDecimal`, `sThousand` and `sGrouping` strings are not in `CEngineStrings.resw`; the probe supplied `.`, `,` and `3;0` (US locale). The upstream test provider reads the user's locale instead.

## Goals / Non-Goals

**Goals:**
- A repeatable oracle build and a driver that makes the C++ engine answer "what does Microsoft Calculator show after these keystrokes".
- A vector format simple enough to parse with the Kotlin standard library and diff in review.
- Evidence that the oracle reproduces upstream's own expectations before anything is generated from it.

**Non-Goals:**
- Any Kotlin calculation code.
- `CalcInputTest`, `RationalTest`, `CalcEngineTests` and `UnitConverterTest`: these exercise internal classes, not keystrokes, and are handled by the changes that port those classes.
- Currency, the date calculator and localisation vectors.
- Running the oracle in CI or from Gradle. Vectors are committed, so only people regenerating them need `g++`.
- Characterising Ratpack truncation: that happens in `ratpack-numbers`, using this oracle.

## Decisions

1. **Build with a plain shell script and `g++`, no CMake.** CMake is not installed and upstream has none; the file list is the 28 `.cpp` files above (everything except `UnitConverter.cpp`). *Alternative:* write a CMakeLists — adds a tool nobody has installed, for a one-shot build.
2. **Upstream is fetched, not vendored.** The script clones `microsoft/calculator` into `build/oracle/upstream` (git-ignored) and checks out the commit from `NOTICE`; it fails if `HEAD` differs. *Alternative:* commit the C++ — bloats the repository and blurs which files are ours.
3. **No edits to upstream; shims live in `tools/oracle/shim/`.** Empty `intsafe.h`/`ppltasks.h`, a `winerror.h` forwarding to upstream's own `winerror_cross_platform.h`, and `-include` flags for the missing standard headers. The build script runs `git status --porcelain` on the clone to prove it is untouched.
4. **The driver is ours (`tools/oracle/driver.cpp`)** and talks a line protocol: one test case per stdin line, `<mode-command-id> <command-id>...` in, `primary<TAB>expression<TAB>ok|err` out. One engine per process, reset between cases, because Ratpack keeps global state (`ChangeConstants`); this is also why cases cannot run in parallel inside one process.
5. **Vector file: line-based, tab-separated, UTF-8, `#` comments.** Fields: `id`, `mode` (`basic`, `scientific` or `programmer`: the mode command sent before the sequence; `basic` is the engine's initial standard mode), `commands` (names, space-separated), `primary`, `expression` (`@` for "not asserted"), `error` (`ok`/`err`, or `@` for "not asserted"), `provenance`. `\t`, `\n`, `\\` are escaped; other characters, including `÷` and `√`, are written as they are. *Alternative:* JSON — the Kotlin standard library cannot parse it and a JSON dependency in `calc-core` would break the "no unnecessary dependencies" rule.
6. **Command names in vectors, ids from a generated table.** `testdata/commands.tsv` is generated from upstream `Command.h` (name, id). Some ids have two names upstream (for example `CommandNot` and `CommandCOM`), so names are unique but ids are not. Vectors stay readable and survive renumbering; the driver and the Kotlin engine both resolve through the table.
7. **Extraction script (`tools/oracle/extract_upstream.py`, standard library only).** It parses `Command name[] = {...}` arrays and `TestDriver::Test(L"…", L"…", name[, cleanup[, isScientific]])` calls in `CalculatorManagerTest.cpp`, decodes C++ wide-string escapes, and reports every call it could not parse. Cases using `std::vector<Command>` (5 of them) are listed as exclusions unless the script handles them. *Alternative:* transcribe by hand — error-prone at 164 cases.
8. **Two vector sets.** `testdata/upstream-manager.tsv` (extracted, ground truth as written by Microsoft) and `testdata/oracle-generated.tsv` (generated by running the oracle on a curated command list: operator precedence, repeated operations, mode changes, error states, the maximum-digit boundary, factorial range ends, programmer-mode word sizes). The first validates the oracle; the second extends coverage using the validated oracle.
9. **Freshness is a script, not a Gradle task.** `tools/oracle/check.sh` rebuilds, replays upstream vectors, regenerates the generated set and diffs it against `testdata/`. The normal build only parses the committed files (`:calc-core:test`).
10. **Kotlin side: parser, validator and a replay seam, test sources only.** `VectorFile` parsing and validation, plus `interface VectorEngine { fun run(mode, commands): Result }` that later engine changes implement. Vectors are read from the repository's `testdata/` through a system property set by Gradle, the same pattern used for the license asset in `app`.

## Risks / Trade-offs

- [The oracle fails some upstream cases for platform reasons (`wchar_t` width, locale)] → The validation requirement lists them in an explicit exclusion file with a reason for each; a surprising number of failures stops this change and is reported rather than excluded to make it pass.
- [Extraction misparses a test and encodes a wrong expectation] → The script reports unparsed calls, and the oracle replay would disagree with a wrongly extracted case, which surfaces it.
- [Oracle bugs are copied into the port] → Intended: the goal is to match Microsoft behaviour. Divergences are recorded as decisions in the changes that introduce them, not silently fixed.
- [Generated vectors encode behaviour that depends on US locale separators] → Mode and locale are recorded in the file header; localisation has its own change.
- [Developers without g++ cannot refresh vectors] → Committed vectors mean they never need to for normal work.
- [Upstream license obligations for derived test data] → Vector files carry the Microsoft copyright and MIT notice in their header, and `NOTICE` lists them.
