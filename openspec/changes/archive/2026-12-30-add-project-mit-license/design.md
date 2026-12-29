# Design

## Context

See `proposal.md` for motivation. Currently, `build.gradle.kts` (`verifyLicenseHeaders`) and `app/build.gradle.kts` (`LICENSE-MICROSOFT.txt` asset bundling) already reference `LICENSE-MICROSOFT` and `NOTICE` explicitly, and `README.md` (`## Licenses`) only documents the Microsoft Calculator license.

## Goals / Non-Goals

**Goals:**
- Establish Exact's own MIT `LICENSE` at the repository root so GitHub and contributors recognize Exact's primary license.
- Keep `LICENSE-MICROSOFT`, `NOTICE`, and per-file derived headers intact and verifiable.
- Verify the root `LICENSE` file in `verifyLicenseHeaders` alongside `LICENSE-MICROSOFT` and `NOTICE`.

**Non-Goals:**
- Changing the in-app third-party notice (`LicenseNotice.kt` / `LICENSE-MICROSOFT.txt` asset), which remains focused on Microsoft's MIT notice.
- Adding per-file copyright headers to original Exact source files (`docs/derived-file-header.md` continues to require headers only on Microsoft-derived files).

## Decisions

1. **Separate root `LICENSE` from `LICENSE-MICROSOFT`**: Placing Exact's MIT license in `LICENSE` while keeping Microsoft's MIT license in `LICENSE-MICROSOFT` follows standard multi-origin repository conventions and allows GitHub's license detector to identify the root `LICENSE` as the project's primary license without breaking any existing `LICENSE-MICROSOFT` references.
   - *Alternative considered*: Combining both copyrights into a single `LICENSE` file. Rejected because `verifyLicenseHeaders`, `app/build.gradle.kts`, and `NOTICE` already depend on `LICENSE-MICROSOFT` as the single source of truth for the Microsoft notice.
2. **Extend `verifyLicenseHeaders` to check `LICENSE`**: Check that `LICENSE` exists at the project root and contains `Copyright (c) 2026 Vijaykoushik, S.` and `Permission is hereby granted, free of charge`, matching the existing check pattern for `LICENSE-MICROSOFT`.

## Risks / Trade-offs

- [In-app licenses screen only shows `LICENSE-MICROSOFT.txt`] → Acceptable for now because in-app notice screens are intended for third-party/upstream attributions; if an app-level "About" license is desired later, it can be added separately without changing `LICENSE`.
