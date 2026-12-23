# Design

## Context

`ratpack-numbers` is archived: `RpNumber`, `RpRat`, `RatContext`, `Num`, `Conv`, `RatArith`, `RatText` reproduce `num.cpp`, `basex.cpp`, `conv.cpp`, `rat.cpp` and the arithmetic part of `support.cpp`, verified by about 17,000 oracle vectors. What remains of Ratpack is about 1,880 lines of C++:

| File | Lines | Functions |
|---|---|---|
| `exp.cpp` | 542 | `_exprat`, `exprat`, `__lograt`, `_lograt`, `lograt`, `log10rat`, `IsEven`, `powrat`, `powratNumeratorDenominator`, `powratcomp` |
| `trans.cpp` | 290 | `scalerat`, `_sinrat`, `sinrat`, `sinanglerat`, `_cosrat`, `cosrat`, `cosanglerat`, `_tanrat`, `tanrat`, `tananglerat` |
| `itrans.cpp` | 327 | `ascalerat`, `_asinrat`, `asinrat`, `asinanglerat`, `_acosrat`, `acosrat`, `acosanglerat`, `_atanrat`, `atanrat`, `atananglerat` |
| `transh.cpp` | 226 | `IsValidForHypFunc`, `_sinhrat`, `sinhrat`, `_coshrat`, `coshrat`, `tanhrat` |
| `itransh.cpp` | 153 | `asinhrat`, `acoshrat`, `atanhrat` |
| `fact.cpp` | 246 | `_gamma`, `factrat` |
| `logic.cpp` | 256 | `lshrat`, `rshrat`, `andrat`, `orrat`, `xorrat`, `boolrat`, `boolnum`, (`remrat`, `modrat`) |

plus `rootrat` (`rat.cpp`), `rattoUi64` (`conv.cpp`) and the transcendental half of `ChangeConstants` (`support.cpp`), which calls `asinrat`, `_exprat` and `_lograt`.

Facts established by reading the upstream source while planning:

- The series functions use macros from `ratpak.h` (`CREATETAYLOR`, `DESTROYTAYLOR`, `NEXTTERM`, `INC`, `DEC`, `SUBNUM`, `ADDNUM`, `MULNUM`, `DIVNUM`) that carry state through a `pret`/`thisterm`/`n2`/`xx` set of locals and stop on a comparison against `rat_smallest` (`pret + term` unchanged at the working precision).
- `scalerat` takes the angle unit (`AngleType`: degrees, radians, gradians) and scales by `rat_360`, `rat_400` or `scale2pi` (which uses `two_pi`), so the angle functions read constants that the context holds and that depend on the configuration history.
- `lshrat`/`rshrat` check `rat_max_exp`/`rat_min_exp`, convert with `rattoi32`, and use `ratpowi32` on `rat_two`; `boolrat` calls `intrat` on both operands and then `boolnum` on the numerators.
- `ChangeConstants` computes `pi` as `6·asin(1/2)` using whatever `rat_half`, `pi` and friends the context holds at that moment (they may come from the precomputed table, from an earlier growth call, or be null on the very first call), so the constants after several calls depend on the order of calls. The oracle's constant dump after each history is the reference.

## Goals / Non-Goals

**Goals**
- Port the functions above, line for line in structure, with the Microsoft header on each file.
- Make `RatContext.configure` complete: the growth branch computes the transcendental constants itself and `growthTranscendentals` disappears.
- Verify every function by differential replay: same raw rational, same error code, over sweeps of inputs, precisions, radixes and angle units.

**Non-Goals**
- No keystroke-level engine, display or localisation.
- No replacement of series by `java.lang.Math`, `BigInteger` or `BigDecimal`; results must be Microsoft's, including their truncation noise.
- No change to the behaviour of anything archived, unless the oracle shows an earlier port is wrong (then it is fixed and recorded here).

## Decisions

1. **Files and visibility.** `Exp.kt` (exp, log, pow, root), `Trig.kt` (`trans.cpp` and `itrans.cpp`), `Hyp.kt` (`transh.cpp`, `itransh.cpp`), `Fact.kt`, `Logic.kt`; all `internal object`s taking a `RatContext` and returning new values, as `RatArith` does. `rootrat` goes with `powrat` in `Exp.kt`, `rattoUi64` in `Conv.kt`.
2. **The Taylor-series macros become one private helper class** (`Taylor`) holding the working values, because the macros mutate locals in place. Its steps are written in the macros' order, since the order of the operations decides which truncation happens when.
3. **Angle unit** is an enum `AngleType { Degrees, Radians, Gradians }` with the upstream order, passed as an integer in the oracle protocol (0, 1, 2; confirmed against `ratpak.h` when writing the driver).
4. **Constants hook removed.** `RatContext.configure` calls the real routine for the transcendental part of the growth branch, in upstream order (`pi`, `two_pi`, `pi_over_two`, `one_pt_five_pi`, `e_to_one_half`, `rat_exp`, `ln_ten`, `ln_two`, `rad_to_deg`, `rad_to_grad`), reading the constants the context holds at that moment, as upstream does. Tests that installed a no-op hook (`RpKotlinEngine`, `ConstantsReplayTest`, `RatpackScenariosTest`) stop doing so, and `ConstantsReplayTest` no longer skips constants. The "fails loudly without the hook" test is replaced by a test that every history configures.
5. **Errors.** Domain and indefinite errors are `CalcException` with the same codes as upstream; the vectors record `throw:0x…`. A function that upstream would never leave (found by the generator's timeout) gets a guard that raises a `CalcException`, recorded here and in the spec, never an exclusion without a note.
6. **Oracle protocol.** New operations in `ratpack_driver.cpp`: `exprat`, `_exprat`, `lograt`, `_lograt`, `log10rat`, `powrat`, `rootrat`, `sinrat`, `cosrat`, `tanrat`, `sinanglerat`, `cosanglerat`, `tananglerat`, `asinrat`, `acosrat`, `atanrat`, `asinanglerat`, `acosanglerat`, `atananglerat`, `sinhrat`, `coshrat`, `tanhrat`, `asinhrat`, `acoshrat`, `atanhrat`, `factrat`, `lshrat`, `rshrat`, `andrat`, `orrat`, `xorrat`, `remrat`, `modrat`, `rattoUi64`. The angle argument is an extra INT operand. Results use the existing raw encoding; `rattoUi64` prints an unsigned decimal.
7. **Vector families** in `gen_ratpack.py`: `exp` (exp, log, pow, root), `trig` (all six trigonometric and inverse functions in each unit), `hyp`, `fact`, `logic`. Inputs: boundary values (0, ±1, ±½, domain limits, large and tiny magnitudes, π multiples) and random rationals, across radixes 2, 8, 10, 16 and precisions at and beyond the table's, using the same `RAT_SETUPS` histories as before, plus a precision sweep for each function since the termination test depends on it.
8. **Budget.** New `testdata/ratpack-*.tsv` files add at most 3 MB (total ≤ 8 MB), and `:calc-core:test` stays under 30 s. If a function is too slow at precision 128 for thousands of vectors, the vector count at that precision is reduced and the reduction is recorded here, not the check.

## Risks / Trade-offs

- [A series stops one term earlier or later in the port] → The termination comparison is ported verbatim and the precision sweeps include the values around where the term count changes; mutation checks (as in `ratpack-numbers`) confirm the sweeps notice.
- [Oracle hangs or crashes on some inputs] → Same policy as before: the generator names the request and stops; any input excluded is listed in this document with the reason.
- [Growth-branch constants depend on call order] → The constant vectors cover the histories of `ratpack-numbers` plus more, including a request that grows, shrinks and grows again.
- [Execution time] → Series at precision 128 are slow in C++ too; the oracle's timeout and the vector budget above bound it. A slow Kotlin port is an issue to fix in this change only if the test budget is exceeded.
- [Large change] → The task groups (exp/log, trigonometry, hyperbolic, factorial, logic, constants) are independent after group 1 and can be reviewed separately.

## Open Questions

- None blocking. If a function's behaviour at a precision the engine never uses is expensive to cover, the precisions covered will be those the engine configures: radixes 2, 8, 10 and 16 with the precisions used by `CalcEngine` (32 and 128 for decimal, see `ratpack-numbers` design).

## Findings during implementation

- **Probe results (task 1.2).** About 1,800 oracle calls over 30 argument values, four configurations (`10/32`, `10/128`, `16/64`, `2/64`) and all functions:
  - No function crashes. The only runaway is the internal `_exprat` with an argument of about 10^6 or more; the public `exprat` rejects those with a domain error before reaching it. Vectors for `_exprat` therefore use arguments of magnitude at most 1,000, and the port needs no guard (Kotlin would loop as upstream does; `_exprat` is `internal` and only `exprat` and `ChangeConstants` call it).
  - Error codes seen: domain (`0x80000001`) from `exp` of large values, `log` of non-positive values, `asin`/`acos` beyond ±1, `acosh` below 1, `atanh` beyond ±1, `factrat` for some arguments, `powrat`/`rootrat`, `tan` at the poles, shifts beyond `rat_max_exp`; divide by zero (`0x80000000`) from `rootrat` and `atanh` for some arguments; indefinite (`0x80000002`) from `remrat` by zero; overflow (`0x80000008`) from `factrat`.
  - No call took more than two seconds at precision 128.

### Exclusions found while generating vectors

- `remrat`/`modrat` vectors use only renormalised operands (non-negative exponents). Upstream `remnum` does not terminate for `modrat` with some negative-exponent operands (first seen as `ratpack/logic/823`), and the engine only produces renormalised rationals. The zero-divisor cases are covered separately.
- `_exprat` vectors use small arguments only; upstream never returns for arguments of about 10^6 and above, and the public `exprat` reduces its argument first.
- `inbetween` in the Kotlin port returns the negated bound when the argument is below it, which is what upstream does by copying the temporarily sign-flipped range; a mutation of that line fails the trig replay.

### Mutation checks (task 8.2)

Mutants that made a replay fail: the `SMALL_ENOUGH_RAT` comparison, the `inbetween` bound, the `asin` and `atan` 0.85 switch, odd/even sign handling in `powrat`, the `lograt2` threshold, dropping the negation in the logarithm of reciprocals, `factrat` fractional and maximum tests, `sinh` sign, `cosh`/`sinh` switch at one, XOR, the `modrat` zero-divisor and sign adjustment.

Mutants that survive, and why they are not worth a vector:
- `INC` limit `BASEX - 1` to `BASEX - 2`: the counter would need about 2^31 series terms to reach the boundary, so it is unreachable.
- `logscale > 0` to `> 1` in `scale2pi`, `>` to `>=` on the half-turn test in the angle variants, and `>` to `>=` in the `e_to_one_half` reduction loop: they differ only when the compared value equals the bound exactly, which random and boundary vectors did not produce; exact-bound inputs are not representable except through `rat_half`-style constants already exercised.
