# Spec Delta

## ADDED Requirements

### Requirement: Separators in a vector file
A vector file MAY declare in its header a line `# separators: decimal=<c> thousand=<c> grouping=<g>`; its vectors are then run and replayed with those strings as `sDecimal`, `sThousand` and `sGrouping`. Without the line the en-US values apply. The validator SHALL reject a declaration with a missing or multi-character separator or a grouping that is not digits separated by `;` and ending in `0`.

#### Scenario: Declared
- **WHEN** a file declares `decimal=, thousand=. grouping=3;0`
- **THEN** its vectors replay with those strings and its expected primary text uses them

#### Scenario: Invalid
- **WHEN** a file declares `grouping=3;2`
- **THEN** loading fails and names the file and line
