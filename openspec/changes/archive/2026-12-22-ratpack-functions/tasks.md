# Tasks

## 1. Oracle and vectors

- [x] 1.1 Add the operations listed in design decision 6 to `tools/oracle/ratpack_driver.cpp` (angle unit as an integer operand; `rattoUi64` as unsigned decimal) and the matching kinds to `RpOps`. Verify: `build.sh` succeeds; a request for each operation returns a result or a `throw:`; an unknown angle value is rejected by the driver.
- [x] 1.2 Probe the oracle for behaviour that shapes the port: which inputs raise which error code, which inputs never finish (with a timeout), how results look for zero, one, domain limits and huge/tiny magnitudes, and what the constants dump shows after each growth history for the ten transcendental constants. Record the findings in design.md. Verify: findings listed; if any function cannot be vectored without exclusions, stop and tell the user before porting.
- [x] 1.3 Add the generator families `exp`, `trig`, `hyp`, `fact`, `logic` to `gen_ratpack.py` with the sweeps of design decision 7, and extend `const` histories with grow–shrink–grow cases. Verify: two runs are byte-identical; vector counts and sizes are within the budget; `check.sh` regenerates them.

## 2. Exponentials, logarithms, powers

- [x] 2.1 Port `_exprat`, `exprat`, `__lograt`, `_lograt`, `lograt`, `log10rat` and the Taylor helper. Verify: the `exp` vectors for these operations replay with zero differences, including domain errors, at several precisions and radixes.
- [x] 2.2 Port `IsEven`, `powrat`, `powratNumeratorDenominator`, `powratcomp` and `rootrat`. Verify: power and root vectors (integer, fractional and negative exponents, negative and zero bases) replay with zero differences.

## 3. Trigonometry

- [x] 3.1 Port `scalerat`, `_sinrat`, `sinrat`, `sinanglerat`, `_cosrat`, `cosrat`, `cosanglerat`, `_tanrat`, `tanrat`, `tananglerat`. Verify: `trig` vectors in degrees, radians and gradians, near multiples of the quarter period and at domain edges, replay with zero differences.
- [x] 3.2 Port `ascalerat`, `_asinrat`, `asinrat`, `asinanglerat`, `_acosrat`, `acosrat`, `acosanglerat`, `_atanrat`, `atanrat`, `atananglerat`. Verify: inverse vectors including |x| = 1, |x| > 1 and large arguments replay with zero differences.

## 4. Hyperbolic functions

- [x] 4.1 Port `IsValidForHypFunc`, `_sinhrat`, `sinhrat`, `_coshrat`, `coshrat`, `tanhrat`, `asinhrat`, `acoshrat`, `atanhrat`. Verify: `hyp` vectors replay with zero differences, including `acosh` below one and `atanh` at ±1.

## 5. Factorial

- [x] 5.1 Port `_gamma` and `factrat`. Verify: `fact` vectors (0 to the engine limit, negatives, non-integers, beyond the limit) replay with zero differences.

## 6. Logic and conversion

- [x] 6.1 Port `lshrat`, `rshrat`, `boolrat`, `boolnum`, `andrat`, `orrat`, `xorrat`, `modrat`, and add `rattoUi64` to `Conv.kt`. Verify: `logic` vectors (negative operands, values at 2^32 and 2^64 boundaries, shifts beyond the exponent limits, zero divisor for `modrat`) replay with zero differences; `remrat` vectors replay too.

## 7. Constants

- [x] 7.1 Implement the transcendental part of the growth branch of `RatContext.configure` and delete `growthTranscendentals`; update the three tests that installed the no-op hook. Verify: `ConstantsReplayTest` compares all 410 constant vectors (plus the new histories) with zero differences and skips nothing; every `RAT_SETUPS` history configures.

## 8. Integration

- [x] 8.1 Update `NOTICE`, `testdata/README.md`, `tools/oracle/README.md`; add scenario tests for each requirement of the spec. Verify: `./gradlew verifyLicenseHeaders` passes with the new files and fails if one header is removed; each spec scenario has a test that names it.
- [x] 8.2 Full verification. Verify: `tools/oracle/check.sh` passes (all vectors regenerate identically), `./gradlew clean build` passes with the oracle rebuilt afterwards (a clean removes `build/oracle`), the budget of design decision 8 holds, and mutation checks of the series termination, scaling and domain tests make the replays fail.
