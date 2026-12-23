# Proposal

## Why

`engine-core` ported the keystroke engines and the manager's command path, but the manager still has no memory list and no history list: `MemorizeNumber`, the per-item memory commands, `SetMemorizedNumbersString` and the history items the engine produces are missing, and the engines are built without a history sink. Both the standard and the scientific screen need them, and the UI changes must not be wired against a manager that is about to change.

## What Changes

- Port `CalculatorHistory` (a bounded list of history items, each with tokens, commands, expression text and result text) and wire it into the standard and scientific engines as their history sink, so finishing a calculation adds an item and reports its index through `OnHistoryItemAdded`.
- Port the manager's history API: `GetHistoryItems` (current mode and per mode), `GetHistoryItem`, `SetHistoryItems`, `RemoveHistoryItem`, `ClearHistory`, `MaxHistorySize`, the history-item load mode that suppresses primary and expression callbacks, and the standard/scientific/programmer history selection of the Microsoft manager.
- Port the manager's memory list: `MemorizeNumber`, `MemorizedNumberLoad`, `MemorizedNumberAdd`, `MemorizedNumberSubtract`, `MemorizedNumberClear`, `MemorizedNumberClearAll`, the 100-item limit, `SetMemorizedNumbersString` (radix-dependent text, digit grouping) and the `SetMemorizedNumbers` and `MemoryItemChanged` callbacks. `SetRadix` reports the memory strings again, as upstream does.
- Extend the vector format and the oracle so that manager operations (memory and history calls with an index) can be part of a sequence and the memory strings, history items and their callbacks can be asserted. Replay all existing vectors unchanged as a regression gate.
- Replace the "not provided in this version" statements of `engine-core` for memory and history.

## Capabilities

### New Capabilities
- `calculator-memory`: the memory list of the manager (store, recall, add, subtract, clear per item, clear all), its limit, and the strings reported for it.
- `calculator-history`: the history list (items with tokens, commands, expression and result, limit, add, remove, clear, per-mode lists) and the engine's reporting of finished calculations to it.

### Modified Capabilities
- `calculation-manager`: history selection per mode, history-item load mode, the new callbacks, and what reset and mode changes do to memory and history.
- `golden-vectors`: manager operations in the command list and a manager-state column.
- `reference-oracle`: the oracle runs manager operations and reports memory strings, history items and callback counts.

## Impact

- `calc-core`: new `CalculatorHistory.kt` and `MemoryList` logic in the `engine` package, changes to `CalculatorManager.kt`, `CalcEngine.kt` (history sink, memory object accessors), `History.kt` (item contents) and `CalcDisplay.kt`.
- `tools/oracle`: `driver.cpp` (operations, state output), `gen_engine.py` and a new generator for memory and history sequences, `vectorfile.py`, `check.sh`.
- `testdata`: new vector files for memory and history; existing files unchanged.
- No new dependencies. No Android or UI code.
