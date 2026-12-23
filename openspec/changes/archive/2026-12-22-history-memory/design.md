# Design

## Context

The engines of `engine-core` are built with a null history sink and a single engine memory value. Upstream's `CalculatorManager` owns two `CalculatorHistory` lists (standard and scientific), a vector of memorized numbers (`Rational`), and talks to the engines through `PersistedMemObject` (a getter that **moves** the engine's `unique_ptr` out, and a setter). The pieces to port are small (`CalculatorHistory.cpp` 89 lines, the memory and history half of `CalculatorManager.cpp`), but the oracle must learn to drive and report them, because today it takes only command ids and reports only primary, expression, error flag and five counters. See proposal.md for scope.

## Goals / Non-Goals

**Goals:**
- Memory list and history list behave exactly as upstream for every defined sequence, verified against the oracle.
- History items hold the same tokens, commands, expression and result as upstream, compared by value.
- Every existing vector file still replays with zero differences.

**Non-Goals:**
- Persisting memory or history (the Windows app does it in the app layer, not in CalcManager). Persistence is for the UI changes.
- Turning a history item back into key presses (the app's view model does it from the item's commands).
- Formatting beyond what `GetStringForDisplay`/`GroupDigitsPerRadix` already do (locale work is `formatting-localization`).

## Decisions

1. **`CalculatorHistory` is a class of its own** (`CalculatorHistory.kt`, `maxSize` constructor argument, the same operations and return values, `IndexOutOfBoundsException` where upstream asserts). It implements the engine's existing `HistoryDisplay` interface, so `History.kt` needs no new seam. Items are immutable data (`HistoryItem(tokens, commands, expression, result)`) with defensive copies of the token and command lists: upstream shares them by `shared_ptr` and the collector replaces rather than mutates them, but the Kotlin collector reuses its lists.
2. **Memory is a list of `Rational` in the manager**, newest first, limit 100, exactly as upstream; strings are produced with the existing `getStringForDisplay` and `groupDigitsPerRadix` of the current engine.
3. **The engine's memory accessor stays a plain getter/setter (it does not move the value out).** Upstream's getter moves the pointer, which leaves the engine with a null memory after `MemorizeNumber` and after the changed-notification of add and subtract; reading it before the next select (`MR` key, `M+` key after `MemorizeNumber`) dereferences null (undefined behaviour). All defined sequences set the value first, so they cannot tell the difference. This is a deliberate difference on undefined paths; the generators exclude the sequences, and a test pins that the engine's memory is still readable.
4. **Out-of-range memory index.** Upstream's `std::vector::at` throws `out_of_range` for load, add and subtract on a non-empty list; `MemorizedNumberClear` ignores it. The Kotlin manager throws `IndexOutOfBoundsException` first, before touching the engine, so a bad call changes nothing (upstream `Select` has already failed at that point too).
5. **History selection follows upstream, including the oddity** that `SetProgrammerMode` leaves the current list pointing at the previous mode's list and that the programmer engine has no sink. `getHistoryItems(mode)` returns the standard or scientific list.
6. **History-item load mode** is one boolean on the manager that gates `setPrimaryDisplay` and `setExpressionDisplay`, as upstream.
7. **Oracle operations in the command list.** Manager operations are written as tokens in the existing `commands` column (`MemorizeNumber`, `MemorizedNumberLoad:1`, ...), listed with a numeric code in a new generated file `testdata/manager-ops.tsv` (ids from upstream's `MemoryCommand` enum 330 to 335 plus codes for the history operations, which have no enum upstream and are assigned here; the code table says so). The driver maps each code (and its index) to the manager call. Alternative considered: a second line format for operations; rejected because every existing tool already splits the command column.
8. **State column.** One more optional column `state` (like `callbacks`), a single text value `memory=a|b|c history=<expr>=<result>[<cmds>]|... added=N memchanged=N memlist=N`, with `\` and `|` escaped. Commands are serialized with the visitor already ported from `SerializeCommandVisitor`, giving integers, so command lists compare as exact numbers rather than object identity. Alternative: separate columns per part; rejected for a wider file format change.
9. **Generators.** (a) A curated list of memory and history sequences (every operation, limits at 100 and 20, error states, mode switches, radix changes with stored values, empty-list add and subtract). (b) Seeded random sequences over the engine key alphabets plus the operations, with the exclusions of decision 3 and 4 enforced by the generator (index always in range, no `MR`/`M+`/`M-` key directly after `MemorizeNumber` without a select, because that is the undefined path). The oracle runs the sequences twice in different order and the generator fails if an answer changes, as `gen_engine.py` does.
10. **Existing vectors are the regression gate.** The Disp class of the driver already ignores history and memory callbacks; wiring the sink must leave every committed `*.tsv` replay at zero differences. The replay harness gains a second manager-level driver for operations; the existing one is untouched.
11. **Size and time budget.** New vector files at most 1.5 MB in total; `:calc-core:test` is already above its 45 s budget (53 s at the end of `engine-core`). This change adds no more than 5 s, and the replay classes stay split per file for parallel runs.

## Findings during implementation

- **Mutation check (task 5.1).** `MUTATE_TARGET=manager python3 tools/oracle/mutate_engine.py <dir>` mutated the manager and the history list (51 mutants: negated and flipped conditions, changed limits and index checks, deleted notification and history calls, append instead of insert at the front). 50 were killed on the first run. The survivor, `PROGRAMMER_MODE_PRECISION = 64` changed to 65, is existing engine code, not new: programmer mode computes with integers and the digit count never reaches the display, so the value cannot be told apart; it is kept as upstream has it.
- **The history text.** An item's expression is the token texts joined by single spaces, and operator tokens carry spaces of their own, so the text is `2   +   3 =` and the unary case `√( 9 ) =`. The first draft of the spec had `2 + 3`; the oracle's real text replaced it in the spec scenarios. A unary function alone adds no item: the item is added by the equals.
- **Operations need no numeric ids.** Design decision 7 planned a code table; the operation tokens are passed to the oracle as text and `manager-ops.tsv` lists name, argument kind, upstream function and meaning, which is all the validator and both drivers need.
- **The state column** has the format of `testdata/README.md`; its separators are U+241D, U+241E and U+241F, which the generators check do not occur in any text. The memory strings are the last list *reported*, not the list itself: `MemorizedNumberClear` reports nothing, so the generators follow every clear with `SetRadixDecimal`, which reports again, to keep their view of the list length true.
- **Size and time.** `memory-history.tsv` is 1.24 MB (budget 1.5 MB); testdata is 8.7 MB. `:calc-core:test` now takes about 61 s on this machine against 53 s before this change: 8 s more than the 5 s allowed, and 16 s over the original 45 s budget. The two replay classes of the new file run in parallel forks like the others; the cost is mostly the 3,941 state comparisons including command serialization. Shrinking the file (fewer random sequences) is the lever if the time matters.
- **No difference from upstream was found on defined paths**: the Kotlin manager matched all 3,941 vectors (forward and reversed) on its first run, including the exact lists of upstream's `CalculatorManagerTestMemory`.

## Risks / Trade-offs

- Undefined upstream paths (decision 3 and 4) mean the Kotlin behaviour there is chosen, not copied. Mitigation: documented, tested directly, and excluded from vectors with a reason.
- A history item's tokens reference engine state. If the Kotlin collector's lists are reused, an item could change after it was added. Mitigation: copies in `addToHistory` and a test that adds an item, continues calculating and compares the item again.
- `SetMemorizedNumbers` is also called by reset and by radix changes, so callback counts change for scenarios that did not report it before. The five counters of existing vectors do not include it, so they are not affected.
- The oracle driver grows a second protocol; a bug there would make a wrong expectation. Mitigation: the existing upstream `CalculatorManagerTestMemory` cases are replayed through the new path and must agree with their asserted values.

## Open Questions

None that change what gets built. Assumption recorded: memory and history persistence is out of this change (decision in Non-Goals).
