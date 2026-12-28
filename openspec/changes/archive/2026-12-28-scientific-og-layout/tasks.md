# Tasks

## 1. Strings & Header Controls

- [x] 1.1 Add string resources for the `Trigonometry` and `ƒunctions` flyout triggers, update `second` to `2ⁿᵈ`, and verify `./gradlew :app:compileDebugKotlin` succeeds.
- [x] 1.2 Add the Scientific `DEG`/`RAD`/`GRAD` and `F-E` bar above `MemoryBar` in `CalculatorScreen.kt` (using `EvenTheme` tokens and `>= 48 dp` touch targets), and verify `:app:compileDebugKotlin` succeeds.

- [x] 1.3 Update `tools/app/gen_keytable.py` to use mathematical notation labels (`¹⁄ₓ`, `²√x`, `³√x`, `xʸ`, `ʸ√x`, `10ˣ`, `2ˣ`, `eˣ`), regenerate `KeyTable.kt` and `keys.xml`, and verify `:app:compileDebugKotlin` succeeds.

## 2. OG 5x7 Scientific Keypad & Flyouts

- [x] 2.1 Rewrite `ScientificKeypad.kt` to implement the upstream 5×7 grid (`2nd`, `π`, `e`, smart `CE`/`C`, `⌫` on row 1; `x²`/`x³`, `1/x`, `|x|`, `exp`, `mod` on row 2; `√`/`∛`, `(`, `)`, `n!`, `÷` on row 3; `x^y`/`y√x`, `7..9`, `×` on row 4; `10^x`/`2^x`, `4..6`, `−` on row 5; `log`/`logᵧx`, `1..3`, `+` on row 6; `ln`/`e^x`, `±`, `0`, `.`, `=` on row 7) for both narrow and wide windows, removing the `HorizontalPager`/`TabRow` and `%`, and verify `:app:compileDebugKotlin` succeeds.
- [x] 2.2 Implement the `Trigonometry` flyout (`2nd`, `hyp`, and 3×2 `sin`/`cos`/`tan`/`sec`/`csc`/`cot` grid) and `Function` flyout (`⌊x⌋`, `⌈x⌉`, `rand`, `dms` 2×2 grid) in `ScientificKeypad.kt` using Material 3 `DropdownMenu` and `EvenTheme` tokens, and verify `:app:compileDebugKotlin` succeeds.

## 3. UI & Unit Tests

- [x] 3.1 Update `CalculatorFlowTest.kt` to remove obsolete `group-pager`/`group-0..2` assertions and add tests covering the 5×7 OG grid (`mod`, `2nd` toggle, smart `CE`/`C`), `DEG`/`F-E` bar, `Trigonometry` flyout (`hyp` + `sin`), `Function` flyout (`⌊x⌋`), and wide-mode docked panel alongside the 5×7 grid; verify `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin` passes.
- [x] 3.2 Run the instrumented `CalculatorFlowTest` suite on an Android device/emulator (using the MIUI-safe `assembleDebug` + `assembleDebugAndroidTest` + `adb install` + `am instrument` flow) and verify all Scientific and Standard tests pass.
