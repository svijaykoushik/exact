# testdata

Golden vectors: keystroke sequences and the exact results Microsoft Calculator shows for them.
The Kotlin engine, the C++ oracle (`tools/oracle/`) and later modules are all tested against these
files. Comparison is always exact string equality; there are no numeric tolerances.

| File | Content | Origin |
|---|---|---|
| `commands.tsv` | `name TAB id` for every upstream `CalculationManager::Command` | generated from upstream `Command.h` |
| `upstream-manager.tsv` | cases extracted from upstream `CalculatorManagerTest` | `tools/oracle/extract_upstream.py` |
| `upstream-manager-exclusions.tsv` | upstream calls that were not extracted, with the reason | same script |
| `oracle-generated.tsv` | cases whose expectation is the oracle's output | `tools/oracle/generate.py` |
| `ratpack-<family>.tsv` | single Ratpack operations on raw numbers (see below); families `numprim`, `conv`, `rat`, `text`, `const`, `exp`, `trig`, `hyp`, `fact`, `logic` | `tools/oracle/gen_ratpack.py` |
| `engine-basic.tsv`, `engine-scientific.tsv`, `engine-programmer.tsv` | one vector per key prefix of seeded random key sequences in each mode, with callback counts | `tools/oracle/gen_engine.py` |
| `engine-long.tsv` | longer sequences (15 to 40 keys) in each mode, final state only, with callback counts | `tools/oracle/gen_engine.py` |
| `engine-replay-exclusions.tsv` | vector ids the Kotlin replay does not run, with the reason (header only: none) | by hand |
| `engine-locale-comma.tsv`, `-dot`, `-indian`, `-nogroup` | the engine with other separator strings; callbacks and state | `tools/oracle/gen_locale.py` |
| `paste-upstream.tsv` | list-driven paste cases of upstream's `CopyPasteManagerTests.cs` (not a vector file; own columns) | `tools/oracle/extract_paste.py` |
| `paste-cases.tsv` | paste cases worked out by hand from `CopyPasteManager.cs`, each with its deciding rule (own columns) | `tools/oracle/gen_pastecases.py` |
| `memory-history.tsv` | manager memory and history operations mixed with keys; callbacks and manager state | `tools/oracle/gen_memhist.py` |
| `session-programmer-vectors.tsv` | the programmer vectors of `engine-programmer.tsv` that use only session keys, the radix and word selections and the bit-edit commands (`setRadix`, `setWordSize`, `toggleBit`), started the way the view model starts the mode; the state column ends with `radix=` and the four renderings of the value and the ungrouped binary text, which the replay compares with `radixRenderings` and `bits` | `tools/oracle/gen_session.py` |
| `session-vectors.tsv` | the standard and scientific vectors above that use only the keys of the session facade (`Key`) and the manager operations it offers, run as the view model does (mode command, then decimal radix); replayed through `CalculatorSession` | `tools/oracle/gen_session.py` |
| `manager-ops.tsv` | the manager operations a command list may contain (name, argument kind, upstream function, meaning) | `tools/oracle/gen_managerops.py` |
| `random-fixed.tsv` | doubles printed as C++ `fixed << setprecision(n)`, to pin the engine's random-number text | `tools/oracle/gen_randomfixed.py` |
| `units-table.tsv` | the unit table of six regions (US, GB, IN, JP, LR, BS): categories with their negative support, units with order, default source/target flags, whimsical flag, English name and abbreviation; not a vector file (own columns, `C` and `U` rows) | `tools/oracle/gen_units_vectors.py` (via `gen_units.py`) |
| `units-vectors.tsv` | unit-converter scenarios run through upstream's own `UnitConverter.cpp` (steps `cat:` `from:` `to:` `k:` `swap`) and the final state: from and to text, units, category, max-digits notices, switched-active flag; not a vector file (own columns) | `tools/oracle/gen_units_vectors.py` with `unit_driver.cpp` |
| `oracle-known-differences.tsv` | vector ids where the oracle is known to differ from the upstream expectation, with a reason (optional; absent when there are none) | by hand |

## Vector file format

UTF-8, `\n` line ends. Lines starting with `#` are comments (the header carries the Microsoft
copyright and MIT notice, because the data is derived from Microsoft's tests or output). Every other
line is one vector with seven TAB-separated fields (eight where the header declares the callbacks column):

1. `id` — unique within the vector set, e.g. `upstream-manager/CalculatorManagerTestStandard/4`.
2. `mode` — `basic`, `scientific` or `programmer`: the mode command sent before the sequence
   (`basic` is the engine's initial standard mode, nothing is sent).
3. `commands` — space-separated command names from `commands.tsv`, sent in order after a reset.
4. `primary` — expected primary display text.
5. `expression` — expected expression display text, or `@` if not asserted.
6. `error` — `ok` or `err`, or `@` if not asserted (upstream's tests do not assert it).
7. `provenance` — `upstream-test <test> call <n> (line <l>) @ <commit>` or
   `oracle <commit>`; required.
8. `callbacks` — optional; present only in files whose `# columns:` header line lists it (the `engine-*.tsv`
   files). The display callback counts since the end of the initial reset:
   `maxdigits=N binop=N input=N norparen=N parens=N` (`parens` is the last parenthesis count).

Inside fields 4–7, backslash is written `\\`, tab `\t` and newline `\n`; everything else, including
non-ASCII such as `÷` and `√`, appears literally. Fields 1–3 and 6–7 cannot contain tabs or newlines.

## Regenerating

Needs `g++`, `git` and `python3` (see `tools/oracle/README.md`). Normal builds and tests only read
the committed files.

```
tools/oracle/build.sh        # build the oracle at the commit pinned in NOTICE
tools/oracle/check.sh        # rebuild, regenerate everything, replay, and fail on any difference
```

## Manager operations and the state column

A `commands` list may contain, next to key names, the manager operations of `manager-ops.tsv`: `Name` for those
that take no argument (`MemorizeNumber`, `MemorizedNumberClearAll`, `ClearHistory`, `SetRadixHex`, ..., `Reset`,
`ResetKeepMemory`) and `Name:n` (a non-negative integer) for the others (`MemorizedNumberLoad:1`,
`RemoveHistoryItem:0`, `HistoryLoadMode:1`). Replays call the manager function of that name. A file whose
`# columns:` line also lists `state` (after `callbacks`) asserts the manager state after the sequence:

```
memory=<m1>␞<m2>...␝history=<expression>␟<result>␟<commands>␞...␝added=<i>,<i>...␝memchanged=<i>...␝memlist=<n>
```

Sections are separated by U+241D, items by U+241E and the parts of a history item by U+241F. `memory` is the last list
reported by `SetMemorizedNumbers`; `history` is the manager's current list (expression text, result text, and the
serialized commands: `N:<neg><sci><dec>:ids` operand, `U:ids` unary, `B:id` binary, `P:id` parenthesis); `added` and
`memchanged` are the indexes reported by `OnHistoryItemAdded` and `MemoryItemChanged`, and `memlist` counts the lists
reported, all since the end of the initial reset. `memory-history.tsv` has ids `memhist/curated/<group>/<n>` (written by
hand in `gen_memhist.py`, including the cases of upstream's `CalculatorManagerTestMemory`) and
`memhist/<mode>/<sequence>/<prefix length>` (seeded random, one vector per step). The generator leaves out what the
Microsoft manager does not define: an index past a non-empty memory list, and the recall, memory-add and
memory-subtract keys on an engine whose memory value the manager moved out. The file is about 1.2 MB.

## Separators and locale files

A file whose header has `# separators: decimal=<c> thousand=<c> grouping=<g>` is run and replayed with those strings as
the engine's `sDecimal`, `sThousand` and `sGrouping` (`--decimal`, `--thousand`, `--grouping` of the oracle driver);
without the line the en-US strings `.`, `,`, `3;0` apply. The grouping is sizes separated by `;` and ending in `0`.
`gen_locale.py` writes four such files (about 0.5 MB together) with curated sequences (digit entry past the grouping
thresholds, fractions, exponents, programmer radixes, memory strings) and seeded random ones.

The oracle driver makes every case start as in a fresh process: it resets the Ratpack decimal separator and zero-fills
its allocations. Upstream's `CCalcEngine::SettingsChanged` reads `m_decimalSeparator` before anything sets it, so with
a non-`.` separator the value left in freed memory by an earlier case changed the next one (a case could answer
`Overflow` or not depending on the cases before it). The zero-fill makes the read deterministic.

## Paste files

`paste-upstream.tsv` and `paste-cases.tsv` are not manager vectors: they hold `id | mode | group | base | bits | …`
columns for `CopyPasteValidator.validatePasteExpression` (`group` is `-` for the group type of the mode). No C# was run
to produce either: the first records what upstream's own tests assert, the second what was derived by reading the C#
source, with the deciding rule in the last column. A replay difference on `paste-cases.tsv` is settled by re-reading
the C#, not by editing the expectation.

## Engine vectors (`engine-*.tsv`)

`gen_engine.py` draws key sequences per mode from key alphabets with a fixed seed, runs each prefix through the oracle
and writes one vector per prefix: ids are `engine/<mode>/<sequence>/<prefix length>` (and `engine-long/<mode>/<n>` for the
long file), so a failing replay names the first key that makes the Kotlin engine differ. Each vector runs on a new
manager (the oracle makes a new `CalculatorManager` per case, because `Reset` clears memory only through the standard
engine). The generator also replays a shuffled copy of its vectors in a fresh oracle process and fails if any answer
changes. Running it twice gives byte-identical files. Sizes: about 2.4 MB for the four files, generation about 100 s.
The random-number key is not in the alphabets (the source is random); `random-fixed.tsv` covers its text.

## Ratpack operation vectors (`ratpack-<family>.tsv`)

Same conventions as above (UTF-8, `#` comments, Microsoft header, `\t \n \\` escapes, exact
comparison). Eight TAB-separated fields:

1. `id` — unique, e.g. `ratpack/numprim/17`.
2. `history` — comma-separated `radix/precision` pairs: the `ChangeConstants` calls made, in order,
   before the operation (may be empty). Needed because upstream keeps constants that depend on the
   history of such calls; one fresh context per history.
3. `op` — the Ratpack function name (`addnum`, `mulrat`, `RatToString`, …).
4. `radix` and 5. `precision` — the arguments passed to the operation (ignored by operations that take none).
6. `operands` — space-separated operands; text operands contain no spaces.
7. `expected` — the result, or `throw:0x<code>` for a calculation error.
8. `provenance` — `oracle <upstream commit> seed <n>`.

Encodings: a **number** is `S:E:L0,L1,...` — sign `+`/`-`, decimal exponent, then the limbs in hex,
least significant first (each limb is an unsigned 32-bit value; upstream's divide can return limbs with
the top bit set). A **rational** is `<number>|<number>` (unreduced numerator and denominator). Integers
are decimal, booleans `true`/`false`, text is escaped as above. Operands are written as raw data, so
no parser under test is needed to read them.

Families: `numprim` (number primitives in radix 2, 8, 10, 16 and 2^31), `conv` (integer, radix and
rational conversions), `rat` (rational arithmetic, comparisons, integer parts, powers, integer
conversion, with precision sweeps), `text` (`StringToNumber`, `StringToRat`, `NumberToString`,
`RatToString` in all three formats), `const` (every constant a context holds after a history of
`ChangeConstants` calls; `const` operands are names, results are numbers/rationals or `null` when the
constant is not set yet). Results of operations that return nothing for invalid input (`StringToNumber`,
`StringToRat`) are `null`.

Deliberately not generated, because the upstream function never terminates or corrupts memory on the
input (see the design of the `ratpack-numbers` change): `divnum` in radix 2^31, `remnum` by zero
(the port raises a calculation error instead), `gcdrat` with a zero numerator or denominator
(double free). Each `ratpack-*.tsv` is at most 5 MB and the whole replay takes well under a second.

Function families: `exp` (exp, logarithms, powers, roots), `trig` (sine, cosine, tangent and inverses, with
the angle unit as the last operand for the `*anglerat` variants: 0 degrees, 1 radians, 2 gradians), `hyp`,
`fact`, `logic` (`and`, `or`, `xor`, shifts, `remrat`, `modrat`, `rattoUi64`). Also not generated: `_exprat` for
arguments of about 10^6 and above (upstream never returns; `exprat` guards against them) and `remrat`/`modrat`
operands with negative exponents (upstream `remnum` does not terminate on some of them; rationals produced by the
engine are renormalised). The `const` family covers the transcendental constants too.
