# Reconnaissance Report — Exact (Kotlin port of Microsoft Calculator engine)

Status: **Revised after approval (Option A, module split, minSdk 26). `bootstrap-project` is being applied; engine work has not started.**
Date: 2026-12-21
Reference source: `microsoft/calculator` @ `e6b8a4e94b5a3e8c29d82372366b72fbf4bfdb5c` (shallow clone, HEAD dated 2026-12-03)

## 0. Even Design System access (resolved)

The first pass could not find the repository because it is **private**: anonymous access and the
active `gh` account (`vijaykoushiksekar`) both returned 404. It is `svijaykoushik/even-design-system`,
readable with the `svijaykoushik` login. Findings are in section 6. Access to the package from Gradle
needs `read:packages` on that login (added 2026-12-21); no separate PAT is required.

## 1. Source architecture (Microsoft Calculator)

### 1.1 What is in the repo and what is relevant

| Area | Path | Relevant? |
|---|---|---|
| Calculation core (C++) | `src/CalcManager` (~14.3k LOC) | **Yes, core of the port** |
| C++ tests | `src/CalculatorUnitTests` (~3k LOC) | **Yes, reference suite** |
| View models, date calc, unit data, localization (C#) | `src/Calculator.ViewModels` | **Partly**: logic yes, Windows plumbing no |
| C# tests | `src/Calculator.Tests` | Date/Unit/History tests useful |
| WinRT interop | `src/CalcManager.Interop` | No (Windows glue) |
| XAML UI | `src/Calculator` | No (replaced by Compose + Even DS) |
| Graphing | `GraphingImpl`, `GraphControl`, `GraphingInterfaces` | **Out of scope** (not in requested feature list) |
| Telemetry | `TraceLogging*` | No |

### 1.2 Calculation core layers (bottom to top)

1. **Ratpack** (`CalcManager/Ratpack/*`, ~5.5k LOC): arbitrary-precision number library.
   - `NUMBER {sign, cdigit, exp, mant[]}` is a sign/exponent/mantissa with internal radix **`BASEX = 2^31`** (`BASEXPWR = 31`).
   - `RAT {pp, pq}` is a numerator/denominator pair of `NUMBER`s.
   - Files: `conv.cpp` (radix conversion and `NumberToString`/`RatToString`, the largest at 1529 LOC), `num.cpp`, `rat.cpp`, `basex.cpp`, `exp.cpp`, `trans*.cpp`/`itrans*.cpp`, `fact.cpp`, `logic.cpp`, `support.cpp` (`ChangeConstants`).
2. **CalcEngine/CEngine** (~3.6k LOC): `Rational` (C++ wrapper over `PRAT`), `RationalMath`, `Number`, `CalcInput` (digit-entry state machine), `CCalcEngine` (`scicomm.cpp` `ProcessCommandWorker`, `scioper.cpp` `DoOperation`, `scifunc.cpp` `SciCalcFunctions`, `scidisp.cpp` display and grouping), and `History.cpp` (`CHistoryCollector`).
3. **CalculatorManager** (`CalculatorManager.cpp`, 608 LOC): owns three engines (standard, scientific, programmer), memory (max 100 items), history per mode, and mode switching. It implements `ICalcDisplay`, the callback interface used to talk to the UI.
4. **UnitConverter** (`UnitConverter.cpp`, 944 LOC) and `NumberFormattingUtils`.
5. **C# layer**: `StandardCalculatorViewModel`, `DateCalculator.cs` (314 LOC), `UnitConverterDataLoader.cs` (867 LOC), `LocalizationSettings.cs`, `CurrencyDataLoader.cs`.

### 1.3 How expressions are "tokenized, evaluated, formatted"

**There is no tokenizer or expression parser.** This changes the port design.

- **Input**: the UI sends discrete `Command` ids (`182` values in `Command.h`) to `CalculatorManager::SendCommand` → `CCalcEngine::ProcessCommand` → `ProcessCommandWorker`. Digit entry is handled by `CalcInput` (limit `MAX_STRLEN = 84` chars).
- **Evaluation**: an immediate-execution, command-driven state machine. Operator precedence is a holding stack (`m_precedenceOpCount`, `ResolveHighestPrecedenceOperation`, `m_openParenCount`). Binary ops go through `DoOperation`, unary/scientific functions through `SciCalcFunctions`. Repeated `=` uses `m_holdVal`.
- **"Tokens"** exist only for the *display* of the expression (`SetExpressionDisplay`, `CHistoryCollector`, `IExpressionCommand`). They are output, not input.
- **Formatting**: `GetStringForDisplay` → `RatToString`/`NumberToString` (`conv.cpp`) with radix and precision → digit grouping and decimal separators in `scidisp.cpp` (`GroupDigitsPerRadix`) → localization applied afterwards in C# (`LocalizationSettings`).
- **Faithful porting means porting the state machine and command semantics**, not writing an expression parser. A "type `2+3*4` as text" feature would be a separate addition. Microsoft's semantics are keystroke-by-keystroke.

### 1.4 Rational arithmetic and precision

- Rationals are exact for `+ − × ÷` (numerator/denominator `NUMBER`s). Transcendental functions (`sin`, `ln`, `exp`, `pow`, …) are series approximations bounded by a precision parameter.
- **"Infinite precision" is therefore only partly true.**
  - `ChangeConstants` sets `g_ftrueinfinite = false`.
  - `RATIONAL_PRECISION = 128` is applied inside `Rational` ops.
  - The display precision is 16 (standard), 32 (scientific) or 64 (programmer) (`CalculatorPrecision`).
  - Factorial is limited to `-1000 … 3249`, and `rat_max_exp = 100000`.
  - Exactly where truncation happens (`trimit`, GCD/`MULGCD`/`DIVGCD` `#ifdef`s in `rat.cpp`) **has not yet been characterised**. That must be done before choosing a Kotlin representation (see 3.2).
- **Global mutable state**: `ChangeConstants(radix, precision)` rewrites file-level globals (`g_ratio`, `rat_nRadix`, `rat_smallest`, `rat_qword`, …). Three engines share these globals in C++. Kotlin must make them per-engine/per-context state, otherwise it is not thread-safe or multi-instance safe.

### 1.5 Windows-dependent functionality

| Dependency | Where | Android/Kotlin equivalent |
|---|---|---|
| `wstring`/`wchar_t` | whole core | `String` (UTF-16; fine) |
| `sal.h`, `winerror.h`, `intsafe.h` | `CalcErr.h`, headers | drop; Kotlin exceptions/result types |
| `ppltasks.h` (`concurrency::task`) | `UnitConverter.h` (currency loading only) | `suspend` functions (currency deferred) |
| `std::wregex` | `scidisp.cpp`, formatting | `kotlin.text.Regex` |
| `IResourceProvider` (+ `CEngineStrings.resw`, 112 entries) | engine strings (operator glyphs, error text) | Kotlin interface; Android `strings.xml` implementation |
| `Windows.Globalization.NumberFormatting` | C# localization | `java.text.DecimalFormatSymbols`/`NumberFormat` |
| `Windows.Globalization.Calendar` (+ Japanese etc. calendar handling) | `DateCalculator.cs` | `java.time` and `java.time.chrono` |
| `Windows.Storage`, `Data.Json`, `ApplicationModel.Resources`, `UI.*` | ViewModels | DataStore/Room, kotlinx.serialization (or `org.json`), Android resources, Compose |

The C++ core already carries cross-platform shims (`sal_cross_platform.h`, `winerror_cross_platform.h`), but the repo has **no CMake**.

### 1.6 Existing tests (reusable)

| Suite | Size | Style | Reuse |
|---|---|---|---|
| `CalculatorManagerTest.cpp` | 1242 LOC, 24 tests | Command sequence → expected display, memory, error and mode-change strings | **High**: convert to data-driven golden vectors |
| `CalcInputTest.cpp` | 371 LOC, 39 tests | Digit-entry unit tests | High |
| `RationalTest.cpp` | 276 LOC, 12 tests | `Rational` ops and modulo, `ChangeConstants(10,128)` | High |
| `CalcEngineTests.cpp` | 358 LOC, 10 tests | Engine-level | High |
| `UnitConverterTest.cpp` | 602 LOC, 17 tests | Unit converter | High |
| `DateCalculatorTests.cs` | 719 LOC, 28 tests | Date diff/add | Medium (Windows `Calendar` assumptions) |
| `HistoryTests.cs`, `UnitConverterViewModelTests.cs` | n/a | Not inspected in depth | To review |

Also `docs/ManualTests.md` holds manual scenarios.

Gap: the unit tests are shallow on transcendental precision. The strongest oracle is **running Microsoft's own C++ engine** (see section 7).

## 2. Licensing

- Code is **MIT**, `Copyright (c) Microsoft Corporation` (`LICENSE`). Derived/ported files must keep that copyright and the MIT permission notice. Plan: a per-file header on ported files, plus `LICENSE-MICROSOFT` and a `NOTICE` section in the repo and in the app's "open source licenses" screen.
- `NOTICE.txt` lists third-party items (e.g. Hebrew OpenType layout logic). They concern UI/fonts, not the calc core. They only need carrying over if we reuse that material. To be confirmed per file as we port.
- Microsoft names, logos and the Windows Calculator icon are not something I verified as covered by MIT. Recommendation (my caution, not a verified legal finding): **don't reuse Microsoft branding/assets** (logo, icon, the name "Windows Calculator"). Decision 2026-12-21: the user-facing display name is the generic "Calculator"; "Exact" (renamed from the working name "Even Calc") is the official project/repository name.
- The Even Design System's own license is unknown (inaccessible).

## 3. Target architecture

### 3.1 Module layout

```
exact/
  calc-core/    pure Kotlin/JVM (kotlin("jvm")), NO android.*, NO UI deps
    ratpack/    Number, Rat, radix conv, exp/log/trig/fact, string formatting
    engine/     Rational, RationalMath, CalcInput, CalcEngine, History collector
    manager/    CalculatorManager (3 engines, memory, history), Command, ICalcDisplay -> Kotlin interface/Flow
  calc-units/   pure Kotlin: UnitConverter + unit data (currency excluded)
  calc-dates/   pure Kotlin: date difference/add via java.time
  app/          Android: Compose UI, ViewModel + StateFlow, resources, persistence
  testdata/     golden vectors (JSON/CSV) derived from Microsoft tests + oracle runs
```

- `calc-core` depends on the Kotlin stdlib only. Localization and engine strings are injected through small interfaces (`EngineStrings`, `NumberSymbols`).
- Android layer: single-activity Compose, `ViewModel` + `StateFlow` (unidirectional data flow), process-death-safe state via `SavedStateHandle`, history/memory persistence with Jetpack DataStore or Room. Keep to Jetpack/AndroidX and avoid extra DI frameworks unless needed.
- `ICalcDisplay` callbacks become an immutable `CalculatorState` snapshot or an event `Flow`, so the UI stays a pure function of state.

### 3.2 Key design decision: Ratpack representation (open, needs a spike)

| Option | Pros | Cons |
|---|---|---|
| **A. Faithful port** of NUMBER/RAT with base 2^31 `IntArray` | Highest chance of identical truncation, rounding and digit output | More code (~5.5k LOC), slower to write |
| **B. `BigInteger` rational** + re-implemented transcendentals | Shorter and idiomatic | **Risks silently changing semantics** (violates your "no silent replacement" rule) |

**Recommendation: A first**, with the C++ oracle as the arbiter. B may replace internals later *only if* differential tests prove byte-identical results over the vector corpus. This is a proposal, not a measured result.

### 3.3 Locale and formatting

Engine emits invariant digit strings. A `NumberSymbols` interface (decimal sep, group sep, grouping pattern, digit set) is implemented on Android from `Locale`/`DecimalFormatSymbols`. Programmer-mode grouping (hex/bin spacing) stays engine-side as in `GroupDigitsPerRadix`.

## 4. Source → target component mapping

| Source (C++/C#) | Target (Kotlin) | Notes |
|---|---|---|
| `Ratpack/*` (`NUMBER`, `RAT`, `conv`, `num`, `rat`, `exp`, `trans`, `itrans`, `fact`, `logic`, `basex`, `support`) | `calc-core/ratpack` | Faithful port; globals → context object |
| `CEngine/Rational`, `RationalMath`, `Number` | `calc-core/engine` | Wraps Ratpack types |
| `CEngine/CalcInput` | `calc-core/engine/CalcInput` | Pure logic |
| `CEngine/scicomm/scioper/scifunc/scidisp/sciset` (`CCalcEngine`) | `calc-core/engine/CalcEngine` | State machine ported 1:1 |
| `CEngine/History.cpp`, `ExpressionCommand*`, `CalculatorHistory` | `calc-core/engine/history` | Serialization of expression commands needed for history reload |
| `CalculatorManager` | `calc-core/manager/CalculatorManager` | `ICalcDisplay` → Kotlin interface |
| `Command.h`, `CCommand.h` | `Command` enum | Keep ids stable for golden vectors |
| `IResourceProvider` / `CEngineStrings.resw` | `EngineStrings` + `strings.xml` | Locale files from 60 locales as a later localization change |
| `NumberFormattingUtils` | `calc-core/format` | |
| `UnitConverter.cpp` + `UnitConverterDataLoader.cs` | `calc-units` | Categories: Volume, Length, Weight, Temperature, Energy, Area, Speed, Time, Power, Data, Pressure, Angle; **Currency deferred** |
| `DateCalculator.cs` | `calc-dates` | `java.time`/`java.time.chrono` (needs API 26+ or core-library desugaring; to confirm) |
| `CurrencyDataLoader`, `CurrencyHttpClient` | later change | Needs external data source and offline cache |
| `StandardCalculatorViewModel` etc. | Android `ViewModel`s | Re-designed, not ported |
| XAML views | Compose + Material3, themed by `EvenTheme` | Design system has tokens only; keypad/display are app code |
| Interop, TraceLogging, Graphing | not ported | |

## 5. Porting difficulties and risks

1. **No parser to lean on**: fidelity depends on porting the 1162-line command state machine exactly, including repeat-equals, implicit multiplication, parenthesis and error states.
2. **Exact-vs-approximate semantics** (1.4): truncation behaviour must be characterised and then reproduced, not assumed.
3. **Global state** in Ratpack must be redesigned for per-engine contexts without changing results.
4. **Performance**: factorial up to 3248 and 128-digit rationals on `IntArray` arithmetic. Needs benchmarks on a low-end device.
5. **Programmer mode**: two's-complement word-size chopping (QWORD/DWORD/WORD/BYTE), `uint64` semantics; Kotlin's signed `Long` makes `ULong` handling error-prone.
6. **History**: reload requires `IExpressionCommand` (de)serialization.
7. **Localization**: 60 locales of resources; digit-set conversion (e.g. Arabic-Indic) happens in C#, not the core.
8. **Date calculator** relies on Windows calendar systems (including Japanese era edge cases); `java.time.chrono` coverage and parity must be tested.
9. **Tooling**: Android SDK is present (`ANDROID_HOME=~/Android/Sdk`, platform `android-36.1`, build-tools `36.0.0`), JDK 17, Node 24. **No Gradle on PATH** (a wrapper must be generated) and no CMake (`g++ 11.4` exists).

## 6. Design system integration (verified against source)

Source: `svijaykoushik/even-design-system` @ `ea5c919`, tag `v1.0.0`. Build and consumption were exercised in
`bootstrap-project` (the app resolves, compiles and unit-tests against it).

- **What it is:** tokens and theming only. `EvenTheme { }` (wraps `MaterialTheme`), `EvenTheme.colors`
  (`EvenColors`: surface, surfaceElevated, card, ink, inkMuted, outline, sage, amber, terracotta and soft variants,
  adjustment), light/dark color schemes, `EvenTypography` (tabular numerals via `tnum`), and `WidgetThemeTokens`
  (Glance). **It has no components** (no button, keypad, list item, sheet). Components come from Material3, which it
  exposes as `api`; calculator-specific pieces (keypad, display, history list) are app code. There is
  nothing to duplicate, and any gap is reported against the design system, not worked around silently.
- **Coordinates:** `com.even:even-design-system:1.0.0`, package `com.even.designsystem`, GitHub Packages
  `https://maven.pkg.github.com/svijaykoushik/even-design-system` (private). POM and AAR confirmed present.
- **Auth:** username plus a token with `read:packages`: Gradle properties `gpr.user`/`gpr.key` or env
  `GITHUB_ACTOR`/`GITHUB_TOKEN`. The `gh` login works (`GITHUB_TOKEN=$(gh auth token --user svijaykoushik)`).
- **Toolchain constraints (from its build):** AGP 9.1.1, Gradle 9.3.1, Kotlin 2.2.10, Compose BOM 2026.06.01,
  JDK 17, minSdk 26, compileSdk 36 minor 1. The project matches all of them and builds.
- **Transitive dependencies:** Compose BOM, `ui`, `ui-graphics`, `material3` and `glance-appwidget` 1.1.1, all `api`.
  The calculator excludes `androidx.glance` (unused; APK 13.4 MB → 11.4 MB; only `WidgetThemeTokens` references it).
  A cleaner fix is to split widgets into a separate artifact in the design system repo.
- **Observed gaps relevant to a calculator:** no spacing/shape tokens outside the widget tokens; no component
  tokens for keypad states (pressed, operator, accent). To be decided when designing the UI changes.
- **License:** the repo declares none; to be settled by the owner if it is ever shared.

## 7. Testing strategy

1. **Golden-vector corpus** (`testdata/`): convert Microsoft's `CalculatorManagerTest`, `CalcInputTest`, `RationalTest`, `CalcEngineTests`, `UnitConverterTest`, and `DateCalculatorTests` into data (command sequence → display/expression/memory/history/error), preserving the source test name and license header.
2. **Differential oracle (proposed, feasibility unverified)**: build `CalcManager` (Ratpack + CEngine + CalculatorManager, without UnitConverter) on Linux with `g++` and a thin driver plus a stub `IResourceProvider`. Run randomized and edge-case command sequences through both engines and compare **exact strings**. The first task of the test-infrastructure change is to prove this builds. If it doesn't, fall back to Microsoft vectors plus independently derived exact expectations.
3. **Exact comparison only**: strings or `Rat` equality. No `delta` comparisons for exact-arithmetic cases. For transcendental functions, compare to the oracle's output to the precision it prints, and document that expectation explicitly.
4. **Per-operation matrix**: normal, edge (zero, overflow, max digits 84, factorial bounds), precision, invalid input (div by zero, domain errors, e.g. `ln(-1)`, `tan(90°)`), negatives, precedence (`2+3*4`, parentheses, unary), formatting/rounding (16/32/64 digits, exponent format, radix groupings), mode switching, memory (100 limit).
5. **Property tests**: ring/field laws on exact rationals; radix round-trips; word-size wraparound.
6. **Android**: ViewModel tests (state transitions), Compose UI tests for keypad flows, instrumented only for UI.

## 8. Proposed OpenSpec changes (each independently verifiable; not yet created)

| # | Change | Verifiable by |
|---|---|---|
| 01 | `bootstrap-project`: Gradle multi-module, JDK/AGP config, licenses/NOTICE, CI-less local checks | `./gradlew build`, license-header check |
| 02 | `test-oracle-and-vectors`: C++ oracle harness + vector extraction + comparison runner | oracle builds; vectors load; runner on a stub |
| 03 | `ratpack-numbers`: NUMBER/RAT, radix conv, add/sub/mul/div, string formatting | vectors + differential tests |
| 04 | `ratpack-functions`: exp/log/pow/root/trig/inverse/hyperbolic/factorial/logic | differential tests at all precisions |
| 05 | `engine-standard`: CalcInput, CalcEngine core, precedence, `CalculatorManager` standard mode | Microsoft standard-mode vectors |
| 06 | `engine-scientific`: parentheses, scientific functions, angle modes, exponential format | scientific vectors |
| 07 | `engine-programmer`: radix, word sizes, bitwise ops, grouping | programmer vectors |
| 08 | `history-memory`: history collector, expression commands, memory ops | vectors + serialization round-trip |
| 09 | `formatting-localization`: `NumberSymbols`, `EngineStrings`, first locales | locale vectors |
| 10 | `units-converter` | Microsoft unit tests |
| 11 | `date-calculations` | Microsoft date tests |
| 12 | `android-shell-and-design-system`: app skeleton, DS dependency, theming. **Blocked on DS access** | app builds; DS component renders |
| 13–15 | `ui-standard`, `ui-scientific`, `ui-programmer` | ViewModel + Compose tests |
| later | `currency-conversion` (external data) | |

03/04 can proceed in parallel with 12 once access is resolved. 05 depends on 03 and 04 only for the functions it uses.

## 9. Decisions requested

All four were decided on 2026-12-21: design system located (private repo, section 0); **Option A (faithful Ratpack port)** approved (3.2); module split and change breakdown approved (3.1, 8); minSdk 26 (matches the design system's own minSdk).
