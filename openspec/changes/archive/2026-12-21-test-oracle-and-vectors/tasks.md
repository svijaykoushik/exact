# Tasks

## 1. Oracle build

- [x] 1.1 Add `tools/oracle/build.sh`: check for `git`, `g++` and `python3` by name, clone upstream into `build/oracle/upstream`, verify the commit against `NOTICE`, verify the tree is clean afterwards, compile the 28 source files with the shims in `tools/oracle/shim/`, and write `build/oracle/oracle`. Verify: a clean run succeeds; temporarily setting a wrong commit fails naming both commits; removing `g++` from `PATH` fails naming it.
- [x] 1.2 Add `tools/oracle/driver.cpp` with the line protocol from design decision 4 and the US-locale separators. Verify: `4 + 3 =` gives `7`, `4 + 3=`, `ok`, `1 ÷ 3 =` gives `0.3333333333333333`, and two cases in one process do not influence each other.
- [x] 1.3 Add `.gitignore` entry for `build/oracle/` (already covered by `build/`; confirm) and document the oracle in `tools/oracle/README.md`. Verify: the documented commands work from a fresh clone of this repository.

## 2. Vector format and extraction

- [x] 2.1 Generate `testdata/commands.tsv` from upstream `Command.h` with a script in `tools/oracle/`. Verify: it contains every enumerator, ids match `Command.h` for `CommandNULL`, `CommandADD`, `CommandEQU` and `Command0`.
- [x] 2.2 Write `tools/oracle/extract_upstream.py` and produce `testdata/upstream-manager.tsv` with Microsoft copyright and MIT header and per-vector provenance. Verify: the script prints counts of parsed, excluded and unparsed calls and the total equals 164; every exclusion has a reason.
- [x] 2.3 Replace the placeholder in `testdata/README.md` with the format specification (design decision 5) and the regeneration commands. Verify: every field and escape rule in the spec is documented.

## 3. Oracle validation

- [x] 3.1 Add `tools/oracle/replay.py` (or shell) that replays `upstream-manager.tsv` through the oracle with exact comparison, prints mismatches and the exclusion list, and exits non-zero on any unexplained mismatch. Verify: runs on the pinned commit; deliberately corrupting one expected value makes it fail naming the vector.
- [x] 3.2 Run it for real and record the outcome in design.md (Context). Verify: result states counts of matching, excluded and mismatching cases. If mismatches appear that are not platform artefacts, stop and report to the user instead of adding exclusions.

## 4. Generated vectors

- [x] 4.1 Add a curated command list and `tools/oracle/generate.py` producing `testdata/oracle-generated.tsv` covering the areas in design decision 8. Verify: running it twice gives byte-identical files.
- [x] 4.2 Add `tools/oracle/check.sh` (rebuild, replay, regenerate, diff). Verify: passes on a clean tree; editing one generated expectation makes it fail with the vector id.

## 5. Kotlin loader

- [x] 5.1 Add the vector parser, validator and `VectorEngine` replay seam to `calc-core` test sources, plus Gradle wiring for the `testdata` location. Verify: `:calc-core:test` loads both vector files; unit tests cover a missing field, a duplicate id, a missing provenance, escapes, and an exact-mismatch report.
- [x] 5.2 Confirm the boundary check still passes. Verify: `./gradlew verifyModuleBoundaries` succeeds and `calc-core` has no new dependency.

## 6. Attribution and integration

- [x] 6.1 Update `NOTICE` to list the vector files and the oracle tooling as Microsoft-derived or Microsoft-output data. Verify: `./gradlew verifyLicenseHeaders` passes and the vector files start with the Microsoft header.
- [x] 6.2 Full verification. Verify: `./gradlew clean build` succeeds without `g++` on `PATH`, and `tools/oracle/check.sh` succeeds with it.
