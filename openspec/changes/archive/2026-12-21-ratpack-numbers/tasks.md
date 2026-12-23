# Tasks

## 1. Oracle at Ratpack level

- [x] 1.1 Add `tools/oracle/ratpack_driver.cpp` and build it as `build/oracle/oracle-ratpack` from `build.sh`, with the protocol of design decision 6 and the operations: `i32tonum`, `Ui32tonum`, `numtorat`, `nRadixxtonum`, `numtonRadixx`, `addnum`, `mulnum`, `divnum`, `remnum`, `mulnumx`, `divnumx`, `numpowi32`, `equnum`, `lessnum`, `zernum`, `gcd`, `addrat`, `subrat`, `mulrat`, `divrat`, `trimit`, `flatrat`, `intrat`, `fracrat`, `ratpowi32`, `rat_equ/neq/lt/le/gt/ge`, `rattoi32`, `rattoUi64`, `StringToNumber`, `StringToRat`, `NumberToString`, `RatToString`. Verify: a request for `addrat 1/3 + 1/6` at radix 10, precision 128 returns a raw result; a division by zero returns `throw:<code>`; building twice gives identical behaviour.
- [x] 1.2 Characterise the raw shape: run a table of probes (zero, one, negatives, multi-limb, positive and negative exponents) and record in design.md which shapes upstream produces, whether limbs ever reach the radix, and whether the limb `Int` assumption holds. Verify: the observed facts replace the "assumed" line in Context. If limbs can reach the radix or beyond, update the plan and tell the user before porting.
- [x] 1.3 Add `tools/oracle/gen_ratpack.py`, the `ratpack-ops` file format (raw encoding, escapes, header) in `testdata/README.md`, and a first small vector file for the number primitives. Verify: two runs are byte-identical (checked); the Kotlin validator (task 2.2) rejects a malformed limb.

## 2. Kotlin foundations

- [x] 2.1 Add a `const` operation to the Ratpack oracle driver that dumps any named constant, a generator `tools/oracle/gen_ratconst.py` that turns upstream `ratconst.h` into the Kotlin constants table, and `RpNumber`, `RpRat`, `CalcException`/`CalcError` and `RatContext` (state, `ratioFor`, the precomputed table, `needsGrowth`; `configure` itself is finished in 5.2), with Microsoft headers. Verify: `ratioFor` equals the oracle's `g_ratio` for radix 2, 8, 10 and 16, every table constant equals the oracle's dump after history `10/32` (the table branch, except `rat_smallest`/`rat_negsmallest` which are recomputed), and `needsGrowth` agrees with which branch the oracle's constants show for several histories; unit tests for context independence.
- [x] 2.2 Add the raw-representation codec and the `ratpack-ops` parser/validator to the `calc-core` test sources, plus a replay harness keyed on operation names. Verify: unit tests for malformed operands, escapes, duplicate ids and mismatch reporting; the first small vector file loads.
- [x] 2.3 Fix the committed vector budget (design, Open Questions): parse and validate cost measured (5,264 vectors in 0.09 s); budget recorded in design.md; the replay cost is re-measured in 3.1 and 5.1 with real operations and the budget adjusted there if needed. Verify: the budget is written in design.md and `:calc-core:test` stays within it.

## 3. Number primitives

- [x] 3.1 Port `addnum`, `mulnum`, `divnum`, `remnum`, `equnum`, `lessnum`, `zernum`, `mulnumx`, `divnumx`, `numpowi32`, `numpowi32x`, `gcd`. Verify: generated vectors for every operation (all radixes 2, 8, 10, 16 and 2^31, several precisions) replay with zero differences; boundary operands included.

## 4. Conversions

- [x] 4.1 Port `i32torat`, `Ui32torat`, `numtorat`, `nRadixxtonum`, `numtonRadixx`, `numtoi32`, `i32factnum`, `i32prodnum` (`i32tonum` and `Ui32tonum` were ported with the primitives because the algorithms call them). Verify: vectors replay with zero differences for all of them, including `INT_MIN` and `UINT_MAX` and several radixes. `rattoi32`/`rattoUi32` move to task 5.1 (they need the rational comparisons and the context constants) and `rattoUi64` is left to `ratpack-functions` (it needs `andrat` and `rshrat` from `logic.cpp`).

## 5. Rational arithmetic

- [x] 5.1 Port `addrat`, `subrat`, `_addrat`, `_subrat`, `mulrat`, `divrat`, `trimit`, `_snaprat`, `rat_equ/neq/lt/le/gt/ge`, `gcdrat`, `flatrat`, `intrat`, `fracrat`, `ratpowi32`, `rattoi32`, `rattoUi32`. Verify: vectors replay with zero differences; separate vectors cover snapping to zero, divide by zero and indefinite, and operands that force truncation at precisions 16, 32, 64 and 128; at least one vector family chains operations so that truncation accumulates.

- [x] 5.2 Finish `RatContext.configure` (both branches of `ChangeConstants`: `rat_smallest`, the arithmetic constants of the growth branch including the `rat_word`/`rat_byte` quirks, `bitsOfPrecision` update; the transcendental part stays a hook for `ratpack-functions`). Verify: for histories `10/32`, `10/128`, `10/128,10/32`, `10/128,10/32,10/128`, `16/64`, `2/64,10/128`, `8/32`, and the first-call state, every constant the context holds equals the oracle's dump, except the transcendental ones after a growth branch, which are listed as not yet comparable.

## 6. Strings

- [x] 6.1 Port `StringToNumber` and `StringToRat` (radix 2/8/10/16, signs, separators, exponents, invalid input behaviour). Verify: vectors replay with zero differences, including malformed and boundary strings.
- [x] 6.2 Port `NumberToString` and `RatToString` with the float, scientific and engineering formats and `stripzeroesnum`. Verify: vectors replay with zero differences, including the scenarios in the `ratpack-arithmetic` spec (`0.3333333333333333`, exponent multiple of three) and the `4 + 3`, `1 ÷ 3` results from the keystroke vectors.

## 7. Integration

- [x] 7.1 Update `NOTICE`, `testdata/README.md` and `tools/oracle/README.md` for the new files and tools. Verify: `./gradlew verifyLicenseHeaders` passes with the new derived files and fails if one header is removed.
- [x] 7.2 Full verification. Verify: `tools/oracle/check.sh` passes (including regeneration of the Ratpack vectors), and `./gradlew clean build` passes with the Ratpack vectors replayed and the module boundary check green.
