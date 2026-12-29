# Tasks

## 1. Chip feedback

- [x] 1.1 Add an instrumented test that captures a held chip and checks that the pixels of its touch area outside
  the drawn chip are unchanged; verify it fails on the current code
- [x] 1.2 Draw the indication of `ActionChip` inside its surface; verify the test of 1.1 passes and that a tap above
  the drawn chip, inside 48 dp, still activates it

## 2. Memory row

- [x] 2.1 Add instrumented tests for a gap tap in the memory row and a tap on the disabled `MR`; verify the gap tap
  fails on the current code
- [x] 2.2 Lay the memory row out with `KeyRow`; verify the tests pass in Scientific and Programmer mode

## 3. Verify

- [x] 3.1 Compare screenshots at rest before and after in Scientific, Programmer and Standard, light and dark;
  verify no difference
- [x] 3.2 Run the unit and instrumented tests; verify all pass
- [x] 3.3 The user presses the chips and types in the memory row on their phone; verify both problems are gone
