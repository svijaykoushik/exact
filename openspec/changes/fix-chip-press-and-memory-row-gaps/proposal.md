# Proposal

## Why

Pressing a chip above the keypad draws the press animation as a square over the chip's rounded shape (reproduced
on the Standard action bar). And the memory row of Scientific and Programmer mode still has the dead gaps and
corners that the keypads no longer have.

## What Changes

- The press, focus and hover feedback of every chip stays inside its rounded shape: the Standard action bar, the
  angle and F-E chips, and the flyout buttons. Their touch areas do not change.
- The `MC MR M+ M- MS M` row of Scientific and Programmer mode gets no dead areas. It looks the same.
- Out of scope: gaps in the scrolling Standard action bar and between the other chips.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `calculator-design-system`: adds requirements for press feedback within the drawn shape and for a memory row
  with no dead areas.

## Impact

`design/CalcKey.kt` (`ActionChip`), `shell/CalculatorScreen.kt` (`MemoryBar`), instrumented tests. No change to
`calc-core` or dependencies.
