# Proposal

## Why

Fast typing drops key presses. A tap that lands between two keys, or on a key's rounded corner, does nothing;
the missing vibration and key sound make this noticeable. By estimate, on a 360 dp wide phone this is about
24% of the Standard keypad and 30% of the Scientific keypad.

## What Changes

- Every point inside a keypad grid activates a key: each key's touch area fills its whole cell, including its
  share of the gaps and the area outside its rounded corners.
- No intended visual change: keys keep their size, spacing, shape and press ripple.
- Covers the Standard, Scientific and Programmer keypads, the converter keypad and the Scientific flyout keys.
- A test for taps that drift slightly; the scroll container is changed only if that test shows dropped taps.
- Out of scope: key order (keys keep acting on release, as upstream does), the memory rows, the chip bars, the
  radix and word-size selectors and the bit toggles.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `calculator-design-system`: adds requirements that keypad grids have no dead areas and keep their press on a
  slight drift.

## Impact

- `design/CalcKey.kt`, `shell/CalculatorScreen.kt` (`KeyRow`, keypad container padding),
  `scientific/ScientificKeypad.kt` (flyout padding), `units/ConverterScreen.kt`.
- Instrumented tests in `app/src/androidTest`.
- No change to `calc-core`, dependencies or the Even Design System.
- A tap in the gap next to `C`/`CE` now clears where it did nothing before.
