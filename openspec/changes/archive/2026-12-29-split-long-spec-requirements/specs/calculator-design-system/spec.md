# Spec Delta

## MODIFIED Requirements

### Requirement: Touch and labels
Every key SHALL have a touch target of at least 48 dp by 48 dp, SHALL have a content description that says what it does (for example "square root", "memory add"), and the display SHALL expose its text for screen readers as one element.

#### Scenario: Instrumented
- **WHEN** the Compose test finds all keys of the scientific screen
- **THEN** each has height and width of at least 48 dp and a non-empty description

#### Scenario: Action bar chip touch target
- **WHEN** a chip-height button in the Standard action bar is measured
- **THEN** its interactive touch target is at least 48 dp tall and it has a non-empty content description

## ADDED Requirements

### Requirement: Action bar chip height
Keys in the Standard mode horizontally scrollable action bar MAY use a smaller chip-like visual height (for example 36 dp). Their interactive touch target SHALL remain at least 48 dp tall, and that visual height token SHALL be documented in `docs/design-system-gaps.md`.

#### Scenario: Chip is smaller than its touch target
- **WHEN** an action bar key is drawn with a visual height below 48 dp
- **THEN** its touch target is still at least 48 dp tall and the height token is listed in `docs/design-system-gaps.md`
