# Design

## Context

The engine side exists and is tested: `CalcEngine` handles `IDC_HEX/DEC/OCT/BIN`, `IDC_QWORD/DWORD/WORD/BYTE`, the bitwise, shift and rotate commands and `IDC_BINEDITSTART..END` (bit toggle); `CalculatorManager` has `setProgrammerMode`, `setRadix` and `getResultForRadix(radix, precision, group)`. `CalculatorSession` is deliberately limited to standard and scientific (its header says the programmer panels are left out), `Key` has no programmer keys, and `SessionMode` has two values. The app has `StandardKeypad`, `ScientificKeypad`, a `ModeSwitcher`, `CalculatorScreen` and a view model that remembers the mode. See proposal.md for scope.

Observed in the code, not assumed: the programmer engine has no history sink (`CalculatorManager.setProgrammerMode` builds it with a null sink) and `calculator-history` already specifies that; the session's `changeMode` sends the mode command then `setRadix(Decimal)`; `CopyPasteValidator.validatePasteExpression` already takes a `ViewMode`, `NumberBase` and `BitLength`, and the session passes `Unknown` for the last two today.

## Goals / Non-Goals

**Goals:**
- Programmer mode usable end to end: keys, radix, word size, bit toggles, paste, memory.
- Session behavior equals the Microsoft view model's for those paths, shown by replaying oracle vectors through the session.
- The screen follows the existing design system and accessibility rules.

**Non-Goals:**
- Engine changes (any engine difference found is recorded as a finding).
- Persisting radix, word size or the value across process death.
- Expression editing mode, narrator announcements, always-on-top, a dedicated landscape layout.
- History in programmer mode (upstream has none).

## Decisions

1. **Additive public API.** New `Key` members, `SessionMode.Programmer`, `setRadix`, `setWordSize`, `toggleBit`, and new `CalculatorState` fields with defaults (decimal, 64, empty renderings, no bits, all decimal digits enabled), so every existing caller and test compiles and standard/scientific states are unchanged except for the added neutral fields. State equality stays value-based.
2. **One session, not a second class.** Programmer mode is a `SessionMode` of `CalculatorSession`, as Microsoft uses one `StandardCalculatorViewModel` for all three modes. `changeMode` already does the right thing for the radix; it gains the programmer command and the word reset. Alternative: a separate `ProgrammerSession`; rejected because memory is shared across modes and the manager is one object.
3. **Word size and radix are read back from the engine**, not mirrored in the session, so the state cannot disagree with the engine after a mode switch or reset. If the engine does not expose the word width publicly enough, add an `internal` getter to the manager; no behavior change.
4. **Radix renderings** come from `manager.getResultForRadix` for 16, 10, 8 and 2 with grouping, then `localizeDisplayValue`, recomputed on every snapshot only in programmer mode (cost: four conversions per key; measured in the tasks, budget a key press stays under one frame on the test phone). In an error they are empty.
5. **Bits** are derived from the exact value: the 64-bit two's-complement pattern masked to the word size, taken from the engine's own conversion used by `tryToggleBit`, not re-derived from display text, so negative values and the word size agree with the engine. `toggleBit(i)` sends `IDC_BINEDITSTART + i` and ignores `i` outside the word size (the engine would otherwise toggle a bit outside the word).
6. **Key enabling is a function of the radix** (a pure rule in `calc-core`, tested), reported in the state and applied in the session so a disabled key is ignored even if a screen sends it. The Microsoft app disables the buttons only; the session guard is an addition and is disclosed here as a deviation with no effect on reachable behavior.
7. **Programmer paste** passes the radix and word size to the validator (`NumberBase`, `BitLength`) instead of `Unknown`; the mapping from engine radix and word to those enums is one small function with a test per value.
8. **Session vectors.** `gen_session.py` is extended to include the programmer engine vectors that use only session keys, with the radix and word commands expressed through `setRadix` and `setWordSize`; vectors that use keys the session does not expose are counted and listed, as for the existing file. Radix renderings and bits are compared too, from the oracle's own `GetResultForRadix` output if the driver prints it; if it does not, the driver gains an option (existing output stays byte-identical, checked against the committed vectors).
9. **Screen structure.** A `programmer` package next to `standard` and `scientific`: `ProgrammerKeypad` (hex digits and operations, using the existing `CalcKey` and `KeyTable`), `RadixSelector` (four rows, tap to select, selected marked, each showing the rendering), `WordSizeSelector`, `BitPanel` (rows of eight bits, two groups of four with a gap, most significant first, in the scrolling column; the same on narrow and wide windows). The mode switcher gets a third entry; `PreferencesModeStore` already stores the enum name, so Programmer round-trips.
10. **History absence in the shell.** When the mode is Programmer the history button and panel are not composed and a history sheet left open by another mode is not shown; the memory bar stays. The wide docked panel has the memory tab only.
11. **Tokens.** Any size or color the design system lacks (bit cell size, nibble gap) goes into `CalcTokens` and `docs/design-system-gaps.md`; no color literals.

## Findings during implementation

- **Checked against the Microsoft source** (`StandardCalculatorViewModel.cs`, at the commit pinned in NOTICE): the radix panel uses precision 64 and `AddPadding` for the binary text, and shows the display text in all four when the hexadecimal text is empty; `IsRecoverableCommand` also accepts A to F and the bit-edit range; the word-size and radix selections are `OnButtonPressed` and `SwitchProgrammerModeBase` (the latter clears an error and goes on). The spec and the session follow these; the first draft of the spec (renderings without padding, bit toggle clearing only) did not.
- **History after programmer mode.** The manager's current history list stays the previous mode's list in programmer mode (upstream's oddity, `calculator-history`), so the session must not forward `selectHistory`, `deleteHistory` or `clearHistory` there: a first test showed `clearHistory` in programmer mode emptying the standard list. The three are ignored in programmer mode.
- **Session guard and out-of-range bits.** The engine records a pending operator in the expression even when a bit-edit command names a bit outside the word (vector `engine/programmer/71/8`: `0 Lsh 0 ÷` where the session shows `0 ÷`). The Microsoft app has no toggle for such a bit, so the session ignores the call (as specified) and the replay does not compare those 11 vectors. Likewise 601 vectors press a digit the radix does not allow, which the Microsoft buttons make impossible; they are not compared (the session ignores the key).
- **Oracle option.** `driver.cpp` gained `--radix` (appends the renderings to the state field); output without it is byte-identical, and `session-vectors.tsv` regenerates byte-identical.
- **Mutation check (task 4.1).** 18 hand-written mutants of the new session code (bit index bounds, mode guards, radix digit sets, padding, recoverable commands, history guards, paste base, bit order, word fallback). Two survived the first run (`index >= wordBits()` and the lower bound, hidden because the engine ignores such a bit unless an operator follows) and were killed by the test `toggleJustOutsideTheWordChangesNothingEvenWithAPendingOperator`; one more (the bit-edit range in `isRecoverable`) was dead code, since no `Key` maps there, and was removed. Two survive as equivalent on every reachable path: the fallback to the display text when the engine returns no hexadecimal text, and the 64-bit default when the engine reports no word width.
- **Size and time.** `session-programmer-vectors.tsv` is 1.08 MB (testdata 11.8 MB). `:calc-core:test` takes about 106 s here against 61 s before this change; the programmer replay alone is about 45 s of CPU (four radix conversions and the bits on every key press) and now runs as three parallel parts. Lever if the time matters: `SAMPLE_PROGRAMMER = 2` in `gen_session.py` halves the file.
- **Not run.** No device was attached, so the Compose tests added to `CalculatorLayoutTest` compile but have not run, and nothing was looked at on a phone (tasks 3.4 and 4.4).
- Bits are the engine's binary text read from the right, as the view model does; Microsoft keeps 64 of them, the session reports as many as the word has.

## Risks / Trade-offs

- A 64-bit pattern does not fit a 360 dp phone at 48 dp targets. Mitigation: rows of eight 40 dp wide, 48 dp tall toggles (decision 11, a disclosed deviation in `docs/design-system-gaps.md`). To be looked at on the device (task 4.4).
- The programmer keypad has about 30 keys; on a small phone it competes with the bit panel and selectors for height. Mitigation: the existing scrolling column; if it is not usable on the test phone (Android 12, small display) the layout is revised before archiving, and the check is recorded.
- Derived bits or renderings could disagree with the engine on negative numbers or word changes. Mitigation: they come from the engine's conversions (decisions 4 and 5) and are compared with the oracle in the vectors.
- `getResultForRadix` is only exercised today by the manager's own tests; the session is its first consumer. Mitigation: the vector comparison in decision 8.
- The session guard for disabled keys (decision 6) differs from Microsoft, which only disables buttons. Mitigation: documented; unreachable from the Microsoft UI.

## Open Questions

None that change what gets built. The two assumptions on landscape and persistence are recorded in proposal.md.

### On-device run (M2010J19SI, Android 12, MIUI, font scale 1.25), 2026-12-23
- The Compose tests (`CalculatorLayoutTest`, `CalculatorFlowTest`) hang unless MIUI is allowed to start the app from the background (`appops set com.even.calculator 10021 allow`; a reinstall resets it). `BrandingRenderTest` does not need it. Result: 25 of 28 passed first; the 3 `BrandingRenderTest` safe-zone failures were a real 0.06 dp overshoot of the body's bottom corners (radius 8, farthest point 33.06 dp), fixed by a 9 dp bottom radius (farthest point 32.71 dp) in the four icon drawables; then 28 of 28 pass. The runner now has `timeout_msec = 60000` so a test that waits for an activity fails after 60 s instead of hanging the run.
- The device found four defects in this change, all fixed: (1) in programmer mode the controls were taller than the window and the display collapsed to zero height; the display now has a fixed minimum height and the controls scroll in the rest; (2) Material 3 reserves a 48 dp touch target per surface, so eight "40 dp" toggles needed 384 dp and `bit-0` got zero width; the minimum is switched off for the bit toggles and the nibble gap is 4 dp (was 12 dp), so eight toggles fit 328 dp; (3) the mode switcher and word-size labels wrapped mid-word at font scale 1.25; they are one line and shrink to fit; (4) three test assertions needed `substring = true` or `performScrollTo()`.
- Seen and not fixed: in programmer mode at 64 bits the eight bit rows sit above the keypad, so the digit keys need scrolling on a 1080x2340 phone; "Programmer" is slightly clipped in its segment at font scale 1.25. A decision is needed on both.
- Not run: TalkBack, rotation, light theme, the layout below 348 dp wide (eight 40 dp toggles plus the gap no longer fit).

