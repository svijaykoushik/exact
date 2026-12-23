# Header for files derived from Microsoft Calculator

Any source file that is derived from `microsoft/calculator` (a port, translation, or adaptation of
an upstream file, or of a substantial part of one) MUST start with exactly this header, as the
first lines of the file, before `package`:

```kotlin
// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// Derived from microsoft/calculator: <upstream path, e.g. src/CalcManager/Ratpack/num.cpp>
```

- The `Derived from microsoft/calculator:` line is the marker. It is mandatory, must name the upstream
  file(s) (comma-separated if several), and is what `./gradlew verifyLicenseHeaders` looks for.
- The upstream commit is recorded once, in `NOTICE`.
- Files that are original work (UI, Android glue, build scripts) must not carry the marker.
- Files not derived from Microsoft code but containing a test vector copied from Microsoft's tests
  are data: record their provenance in the data file's own `source` fields (see `testdata/`).

The check scans `*/src/**/*.kt`, `*.kts` and `*.java` in every module.
