# Proposal

## Why

Every calculation in Microsoft Calculator runs on Ratpack: numbers are stored as limb arrays in radix 2^31 and rationals are kept as unreduced numerator/denominator pairs that are truncated to a precision. Results such as `0.3333333333333333` or a value snapped to zero after a subtraction come from those exact mechanics, so the Kotlin port must reproduce them, including truncation and snapping, not merely approximate decimal maths. Nothing else (engine, functions, display) can be built or tested until this layer exists, and the oracle from `test-oracle-and-vectors` can now check it.

## What Changes

- Port the Ratpack number layer to pure Kotlin in `calc-core`: the number and rational representations, creation and conversion between integers, radixes, numbers and rationals, `+ − × ÷` for numbers and rationals, the precision trimming (`trimit`) and result snapping (`_snaprat`), comparisons, `gcd`, integer and fractional parts, integer powers, and conversion to and from strings in all three number formats.
- Replace Ratpack's file-level globals (`g_ratio`, `g_ftrueinfinite`, the constants and `ChangeConstants`) with a per-engine context object, keeping `ChangeConstants`' lazy "only recompute when more precision is needed" behaviour, because it changes results.
- Extend the oracle with a Ratpack-level driver that runs single operations on raw number representations and reports raw results, so every operation can be compared limb by limb, not only through the display text.
- Add a second vector family (`ratpack-ops`) and a deterministic generator for it, then replay it against the Kotlin port.

Out of scope, left to `ratpack-functions`: exp/log/pow/root, trigonometry and inverse/hyperbolic functions, factorial, bitwise logic and shifts, `remrat`/`modrat`, the 64-bit conversion `rattoUi64` (it needs the bitwise operations), and the transcendental constants (`pi`, `ln_ten`, `e_to_one_half`, angle factors) that `ChangeConstants` computes with them. The context will expose a clear extension point for them.

## Capabilities

### New Capabilities
- `ratpack-arithmetic`: behaviour of the Kotlin number and rational types: representation, conversions, `+ − × ÷`, precision trimming and snapping, comparison, and string conversion, matching the Microsoft engine.

### Modified Capabilities
- `reference-oracle`: adds a requirement that the oracle can run individual Ratpack operations on raw representations.
- `golden-vectors`: adds a requirement for Ratpack operation vectors (a second vector family with its own columns) and how they are checked.

## Impact

- `calc-core` gains production code for the first time (package `com.even.calculator.calccore.ratpack`), with Microsoft headers on each derived file; `verifyLicenseHeaders` starts covering real files.
- `tools/oracle/` gains a second driver and generator; `testdata/` gains `ratpack-ops*.tsv` files; `NOTICE` lists them.
- No dependencies are added. Kotlin standard library only; no `java.math.BigInteger` in the port itself (see design.md).
- Roughly 3,200 lines of C++ are covered (`conv.cpp`, `num.cpp`, `basex.cpp`, `rat.cpp` and part of `support.cpp`). If review finds the change too large, the task groups split cleanly at group boundaries.
