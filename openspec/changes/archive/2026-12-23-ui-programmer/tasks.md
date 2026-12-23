# Tasks

## 1. Session surface (calc-core)

- [x] 1.1 Add the programmer keys to `Key` with the engine commands of the Microsoft keypad (hex digits, And, Or, Xor, Nand, Nor, Not, shifts, rotates); update the file header and the `Key` KDoc that says programmer keys are not here
- [x] 1.2 Add `SessionMode.Programmer`, the radix and word-size types, and the new `CalculatorState` fields with neutral defaults; check the existing session tests and vectors still pass unchanged
- [x] 1.3 Implement `setRadix`, `setWordSize` and `toggleBit` in `CalculatorSession`, the programmer branch of `changeMode` (QWORD, decimal, 64-digit precision, empty history), and read radix and word width back from the engine (add an `internal` getter if needed)
- [x] 1.4 Key enabling by radix and the session guard; radix renderings (hex, decimal, octal, binary, grouped, localized, empty in an error); bits from the engine conversion
- [x] 1.5 Programmer paste: map radix and word size to `NumberBase` and `BitLength` and pass them to `CopyPasteValidator`
- [x] 1.6 Unit tests for every scenario of `calculator-programmer` and the modified `calculator-session` requirements (including negative values, each word size, out-of-range bit, disabled digit, error then programmer key)

## 2. Vectors

- [x] 2.1 Extend `tools/oracle/gen_session.py` (and the driver option if the oracle does not print the radix renderings) for programmer sequences; count and list skipped vectors; check the output is byte-identical on a second run and that the existing session vectors are unchanged
- [x] 2.2 Replay the programmer session vectors in `:calc-core:test`, comparing primary, expression, error flag, memory, renderings and bits exactly; measure size and test time against the budget

## 3. App screen

- [x] 3.1 `programmer` package: `ProgrammerKeypad`, `RadixSelector`, `WordSizeSelector`, `BitPanel`, built from `CalcKey`, `KeyTable` and Even tokens; tokens the design system lacks in `CalcTokens` and `docs/design-system-gaps.md`
- [x] 3.2 Wire the view model (`setRadix`, `setWordSize`, `toggleBit`), the third mode switcher entry, the mode store round trip, and the hidden history control and panel in programmer mode
- [x] 3.3 Strings and accessibility: spoken descriptions for every control, bit toggle announcement of position and value, disabled state in the tree
- [x] 3.4 Compose tests: radix selection enables A to F and shows the renderings, bit toggle changes the value, byte word shows eight toggles, programmer mode has no history button, mode remembered, contrast of set and unset bits in light and dark

## 4. Verification

- [x] 4.1 Mutation check on the new session code (radix, word, bit index and enabling conditions): each mutant fails a test or is recorded as equivalent
- [x] 4.2 Update `README.md`, `calc-core/README.md` and `NOTICE` if a ported file is added; the derived-file header check covers new files
- [x] 4.3 `./gradlew clean build` (credentials passed at build time only), `tools/oracle/check.sh`, `openspec validate ui-programmer --strict`; report results. Done: clean build passed after the last code change (2m 6s), `check.sh` passed earlier (the oracle and vectors did not change after it), `openspec validate --strict` reports the change valid (CLI 2.4.2; three long requirements were shortened and the redundant "State content" modification was dropped in favour of the added "Programmer state")
- [ ] 4.4 On the test phone: the keypad, selectors and bit panel at 64 bits on a narrow window, rotation keeps the value, TalkBack reads the bit toggles; leave unticked and report if not run on a device
