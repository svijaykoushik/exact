## MODIFIED Requirements

### Requirement: Key roles
Keys SHALL have roles (digit, operator, function, equals, clear, memory, toggle) with a container and content color per role in light and dark from Even Design System colors, and visible pressed, focused and selected states. Operator and equals keys SHALL use `colorScheme.primary` (Sage Green) with `onPrimary` as content, with a pending operator shown selected. Clear and memory keys SHALL use the same tokens as function keys.

#### Scenario: Operators in primary
- **WHEN** the operator or equals role is resolved in the light and the dark theme
- **THEN** its container equals `MaterialTheme.colorScheme.primary` and its content equals `colorScheme.onPrimary` of that theme

#### Scenario: Clear and memory match function
- **WHEN** the clear or memory role is resolved in the light and the dark theme
- **THEN** its container, content, and border equal those of the function role

#### Scenario: Pending operator
- **WHEN** `2` and `+` are pressed
- **THEN** the add key is shown selected and the other operators are not

#### Scenario: Roles resolve
- **WHEN** each role is resolved in light and dark themes
- **THEN** it returns Even token colors and none is transparent
