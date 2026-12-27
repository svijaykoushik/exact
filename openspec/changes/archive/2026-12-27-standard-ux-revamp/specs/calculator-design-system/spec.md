# Delta for calculator-design-system

## MODIFIED Requirements

### Requirement: Touch and labels
Every key SHALL have a touch target of at least 48 dp by 48 dp, SHALL have a content description that says what it does (for example "square root", "memory add"), and the display SHALL expose its text for screen readers as one element. Keys in the Standard mode horizontally scrollable action bar MAY use a smaller chip-like visual height (for example 36 dp) provided their interactive touch target remains at least 48 dp tall, with that visual height token documented in `docs/design-system-gaps.md`.

#### Scenario: Instrumented
- **WHEN** the Compose test finds all keys of the scientific screen
- **THEN** each has height and width of at least 48 dp and a non-empty description

#### Scenario: Action bar chip touch target
- **WHEN** a chip-height button in the Standard action bar is measured
- **THEN** its interactive touch target is at least 48 dp tall and it has a non-empty content description

### Requirement: Key roles
Keys SHALL have roles (digit, operator, function, equals, clear, memory, toggle) with a container and content color per role, in light and dark, taken from the Even Design System colors, and a visible pressed, focused and selected state. The operator keys (`÷`, `×`, `−`, `+`) SHALL use the primary color (`colorScheme.primary`, Sage Green) as container with `onPrimary` as content; the operator pending in the expression SHALL be shown selected. The equals key SHALL use a different accent from the operators.

#### Scenario: Operators in primary
- **WHEN** the operator role is resolved in the light and the dark theme
- **THEN** its container equals `MaterialTheme.colorScheme.primary` and its content equals `MaterialTheme.colorScheme.onPrimary` of that theme

#### Scenario: Pending operator
- **WHEN** `2` and `+` are pressed
- **THEN** the add key is shown selected and the other operators are not

#### Scenario: Roles resolve
- **WHEN** each role is resolved in light and dark themes
- **THEN** it returns Even token colors and none is transparent
