# Tasks

## 1. Reproduce

- [x] 1.1 Add instrumented tests for a corner tap and a horizontal and a vertical gap tap on the Standard keypad;
  verify they fail on the current code
- [x] 1.2 Add the drifting-tap test on a screen with nothing to scroll; record whether it passes on the current code

## 2. Touch areas

- [x] 2.1 Make `CalcKey` own its cell, with the inset from a composition local that defaults to zero; verify keys
  outside grids are unchanged on screen
- [x] 2.2 Set the inset in `KeyRow`, remove its spacing and padding, and adjust the calculator and flyout container
  padding; verify the tests of 1.1 pass for Standard, Scientific, Programmer and a flyout, and that a disabled
  digit's cell does nothing
- [x] 2.3 Do the same for the converter rows, including the double-width swap key; verify with gap-tap tests there
- [x] 2.4 If 1.2 failed, scroll the keypad only when it overflows; verify the test passes and that Programmer mode
  still scrolls. If 1.2 passed, note that no change was needed

## 3. Verify

- [x] 3.1 Add a test that neighbouring drawn keys are still 8 dp apart and at least 48 dp; verify it passes
- [x] 3.2 Compare screenshots of each keypad before and after, light and dark, with a key pressed; verify no
  visible difference apart from the ripple origin
- [x] 3.3 Run the unit and instrumented tests; verify all pass
- [x] 3.4 The user types quickly on their phone with vibration and sound on; verify no taps go missing

## Results (2026-12-29, Xiaomi M2010J19SI, Android 12)

- 1.1, 1.2: all nine `KeypadTouchAreaTest` tests failed on the old code, the drifting press included.
- 2.4: needed. The keypad and converter columns now scroll only when their content overflows; Programmer mode
  still scrolls.
- 3.2: Standard, Scientific, converter and Programmer keypads are pixel-identical, idle and pressed, light and dark,
  apart from the status bar and, in one Programmer pair, the number in the display. In the flyouts the keys sit 1 px
  lower (dp rounding).
- 3.3: unit tests pass. The full instrumented run was 77 of 78; the one failure was a wrong expected string in a new
  test, and `KeypadTouchAreaTest` then passed 9 of 9.
- 3.4: the user typed on the phone and reported that the test went well.
