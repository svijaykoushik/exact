# Proposal

## Why

Two requirements are longer than the 500 characters `openspec validate --strict` allows, so strict validation fails.
Each states more than one behavior.

## What Changes

- Move the action bar chip height out of "Touch and labels" into its own requirement.
- Move `canClearEntry` out of "State content" into its own requirement.
- No behavior or code changes.

## Capabilities

### New Capabilities
- *(none)*

### Modified Capabilities
- `calculator-design-system`: "Touch and labels" is split in two.
- `calculator-session`: "State content" is split in two.

## Impact

- Spec files only.
