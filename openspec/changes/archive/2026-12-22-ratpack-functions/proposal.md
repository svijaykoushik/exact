# Proposal

## Why

`ratpack-numbers` ported the arithmetic layer of Microsoft Calculator's Ratpack. Everything a scientific or programmer calculator does beyond `+ − × ÷` — powers and roots, logarithms and exponentials, trigonometry in three angle units, hyperbolic functions, factorial, bitwise operations and shifts — is built on a second layer of Ratpack, and so are three constants the engine reads at start-up (`pi`, `e^(1/2)`, `ln 10` and their relatives). The numbers these functions return depend on exact series, scaling and truncation steps, so they can only be matched by porting the code, not by calling `kotlin.math`. The standard-calculator engine can start without this layer, but the scientific and programmer engines and the 50 constant vectors deferred by `ratpack-numbers` cannot.

## What Changes

- Port to pure Kotlin in `calc-core` (package `com.even.calculator.calccore.ratpack`): `exp.cpp` (`_exprat`, `exprat`, `_lograt`, `lograt`, `log10rat`, `powrat` and its helpers), `trans.cpp` (sine, cosine, tangent and their angle-unit variants, `scalerat`), `itrans.cpp` (inverse trigonometry and `ascalerat`), `transh.cpp` and `itransh.cpp` (hyperbolic functions and inverses), `fact.cpp` (`factrat`, `_gamma`), `logic.cpp` (`andrat`, `orrat`, `xorrat`, `lshrat`, `rshrat`, `boolrat`, `boolnum`, `remrat`, `modrat`), `rootrat` from `rat.cpp`, and `rattoUi64` from `conv.cpp`.
- Install the real implementation of `RatContext.growthTranscendentals`, so a growth-branch `ChangeConstants` computes `pi`, `two_pi`, `pi_over_two`, `one_pt_five_pi`, `e_to_one_half`, `rat_exp`, `ln_ten`, `ln_two`, `rad_to_deg` and `rad_to_grad` exactly as Microsoft does; the context no longer needs the no-op hook in tests, and the 50 deferred constant vectors become comparable.
- Extend the Ratpack oracle driver with these operations and the angle-type argument, add vector families for them, and replay them against the port with zero differences.

Out of scope: the keystroke-level calculator engine and the display (`engine-*` changes) and anything outside Ratpack. `remrat` was already ported in `ratpack-numbers` because `intrat` needs it; this change adds the oracle operation and vectors for it.

## Capabilities

### New Capabilities
- `ratpack-functions`: behaviour of the Kotlin port of the Ratpack function layer: exponentials, logarithms, powers and roots, trigonometric, inverse and hyperbolic functions in the three angle units, factorial and gamma, bitwise operations and shifts, remainder and modulo, 64-bit conversion, and the transcendental constants of `ChangeConstants`, matching the Microsoft engine including its domain errors and truncation.

### Modified Capabilities
- `reference-oracle`: the Ratpack oracle also runs these operations.
- `golden-vectors`: adds the function vector families and the comparison of the previously deferred constants.

## Impact

- `calc-core` gains about 2,000 lines of derived Kotlin (≈1,880 lines of C++ across seven files), each with the Microsoft header; `NOTICE` lists them.
- `tools/oracle/ratpack_driver.cpp` and `gen_ratpack.py` grow; `testdata/` gains `ratpack-<family>.tsv` files for the new families (budget in design.md).
- `RatContext.configure` loses its "growth branch needs `ratpack-functions`" failure path.
- No dependencies are added; the port does not use `BigInteger` or floating point.
- Risk: these functions are iterative, so a single difference in truncation can show up as a last-digit difference only for some inputs; the vectors therefore sweep inputs and precisions rather than a few samples (design.md).
