# Tasks

## 1. Localization settings

- [x] 1.1 `LocaleData` and `LocalizationSettings` (default = en-US fallback, `localizeDisplayValue`, `getEnglishValueFromLocalizedDigits`, `removeGroupSeparators`, digit predicates, getters) with the Microsoft header and the unit tests transcribed from `LocalizationSettingsTests.cs` (those that do not need `DecimalFormatter`)
- [x] 1.2 `JvmLocaleProvider`: digits, separators, grouping from the decimal pattern, fallbacks; tests for en-US, de-DE, en-IN, ar-AE (Arabic-Indic digits) and an unknown locale, run on the JDK of the build

## 2. Engine wiring and differential vectors

- [x] 2.1 Public manager construction with `LocalizationSettings`, internal `LocaleResourceProvider`; default behaviour unchanged (every committed vector replays with zero differences)
- [x] 2.2 `driver.cpp` options `--decimal`, `--thousand`, `--grouping`; `vectorfile.py` and Kotlin `VectorFile` accept and validate the `# separators:` header line; `oraclerun.py` passes it
- [x] 2.3 `gen_locale.py`: key sequences with four separator triples (comma decimal with dot grouping, en-US-like dot decimal with comma grouping, `3;2;0`, no grouping `0;0`) including programmer radixes and memory strings, output `engine-locale-*.tsv`; shuffled-order double run; deterministic
- [x] 2.4 Kotlin replay classes (forward and reversed) for the new files; fix any difference found in the engine and note it in design.md

## 3. Paste validation

- [x] 3.1 Enumerations and `CopyPasteValidator` (`validatePasteExpression`, `extractOperands`, `expressionRegExMatch`, `getMaxOperandLengthAndValue`, `sanitizeOperand`, `tryOperandToULL`, `operandLength`, limits) with the Microsoft header, regexes with `UNICODE_CHARACTER_CLASS`
- [x] 3.2 Transcribe the assertions of `CopyPasteManagerTests.cs` that do not need the view model into Kotlin tests with the same data
- [x] 3.3 `testdata/paste-cases.tsv` with hand-derived cases and the deciding rule per case (all modes, bases, bit lengths, signs, exponents, prefixes and suffixes, limits 512/100/16/32/4, `ULong` bounds, Unicode digits); a Kotlin test replays it

## 4. Verification and documentation

- [x] 4.1 Mutation check of `LocalizationSettings`, the provider and `CopyPasteValidator` (extend `mutate_engine.py` target list); every survivor killed or argued equivalent in design.md
- [x] 4.2 `NOTICE`, `testdata/README.md`, `tools/oracle/README.md`, `calc-core/README.md`, license header check covers the new packages
- [x] 4.3 `check.sh` with the new generator, clean build with credentials at build time, oracle rebuilt, test time and testdata size measured and reported, `openspec validate formatting-localization --strict`
