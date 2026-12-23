# Proposal

## Why

The engine already implements the programmer calculator (binary, octal, decimal and hexadecimal radixes, 64/32/16/8-bit words, bitwise, shift and rotate operations, bit toggling; see `calculator-engine`), and the manager can select it. Nothing above the engine exposes it: `Key` has no programmer keys, `CalculatorSession` and `SessionMode` stop at standard and scientific, and the app has no programmer screen. This change adds the session surface and the screen so the programmer calculator can be used and verified on a device.

## What Changes

- Add programmer keys to `Key` (hex digits A to F, And, Or, Xor, Nand, Nor, Not, left and right shift, logical right shift, rotate and rotate through carry, the two shift variants of the Microsoft keypad) and the operations `setRadix`, `setWordSize` and `toggleBit(index)` to `CalculatorSession`, each mapped to the engine command the Microsoft view model sends.
- Add `SessionMode.Programmer`. Entering it does what `SetCalculatorType` does for programmer mode (clear error, decimal radix, 64-digit precision, QWORD word, memory kept). It has no history list, as upstream.
- Extend `CalculatorState` with the radix, the word size, the four radix renderings of the current value (as the Microsoft radix panel shows them), the bit pattern as a list of bits, and which keys are enabled for the radix (digits above the radix are disabled, as `ProgrammerRadixPanel` does).
- Programmer paste: validate with `CopyPasteValidator` using the current radix and word size instead of `Unknown`.
- App: a Programmer entry in the mode switcher, a programmer keypad, a radix selector with the four renderings, a word-size selector, and a bit-flip panel (one toggle per bit, grouped by nibble, scrollable on a phone). History is hidden in this mode; memory stays.
- Replace "Standard and Scientific and no others" in `app-shell` and the "programmer panels left out" statements of the session.

## Capabilities

### New Capabilities
- `calculator-programmer`: the programmer calculator as the session exposes it: radix, word size, bit operations, bit toggling, radix renderings, key enabling, paste.

### Modified Capabilities
- `calculator-session`: public surface (three modes), state content (programmer fields), mode change, paste (radix and word size), and the session vectors (programmer sequences).
- `app-shell`: modes offered, panels (no history in programmer mode), programmer controls.
- `calculator-design-system`: roles and layout for the bit-flip cells and the radix and word-size selectors.

## Impact

- `calc-core`: `Key.kt`, `CalculatorSession.kt`, `CalculatorState.kt` (public API additions; existing members unchanged). No engine change is planned; any engine difference found while replaying is a finding, not a silent fix.
- `testdata`, `tools/oracle`: programmer session vectors generated from the existing engine vectors that use only session keys (extension of `gen_session.py`).
- `app`: new `programmer` package (keypad, bit panel, selectors), changes to `CalculatorScreen.kt`, `CalculatorViewModel.kt` (mode store keeps Programmer), `ModeSwitcher.kt`, string resources.
- `docs/design-system-gaps.md`: new tokens the screen needs and the design system lacks.
- No new dependencies. Currency, units and dates are out of scope.

## Assumptions

- Persisting the radix and word size across process death is out of scope (the mode is already remembered; the rest follows the existing rule that calculation state may be lost).
- Dedicated landscape layouts are out of scope; the keypad scrolls as the scientific keypad does.
- Behavior of the Microsoft programmer view model beyond the above (expression editing mode, narrator text, always-on-top) stays left out as in the current session.
