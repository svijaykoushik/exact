# Spec Delta

## ADDED Requirements

### Requirement: Oracle separators
The oracle driver SHALL accept `--decimal`, `--thousand` and `--grouping` and answer the engine's `sDecimal`, `sThousand` and `sGrouping` resources with them; without the options the answers are `.`, `,` and `3;0`, and the output for existing vector files is byte-identical.

#### Scenario: Comma decimal
- **WHEN** the oracle runs `1 . 5` with `--decimal ,`
- **THEN** the primary display is `1,5`
