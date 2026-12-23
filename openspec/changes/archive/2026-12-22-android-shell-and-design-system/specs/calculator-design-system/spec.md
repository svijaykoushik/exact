# Spec Delta

## Purpose
The calculator's visual language: tokens and components built on the Even Design System, with accessibility and contrast rules that can be tested.

## ADDED Requirements

### Requirement: Built on Even tokens
Calculator colors SHALL come from `EvenTheme.colors` and `MaterialTheme`; the app SHALL NOT define a second palette, type scale or theme. Tokens the design system lacks (spacing, shapes, key sizes, key roles) SHALL live in one app package, and each such gap SHALL be listed in `docs/design-system-gaps.md` for the design system owner.

#### Scenario: No duplicate palette
- **WHEN** the app sources are searched for `Color(0x…)` literals outside previews and tests
- **THEN** there are none, and every color is read from `EvenTheme.colors` or `MaterialTheme.colorScheme`

### Requirement: Key roles
Keys SHALL have roles (digit, operator, function, equals, clear, memory, toggle) with a container and content color per role, in light and dark, taken from the Even Design System colors, and a visible pressed, focused and selected state. The operator keys SHALL use the primary color (`colorScheme.primary`) as container with `onPrimary` as content; the operator pending in the expression SHALL be shown selected. The equals key SHALL use a different accent from the operators.

#### Scenario: Operators in primary
- **WHEN** the operator role is resolved in the light and the dark theme
- **THEN** its container equals `MaterialTheme.colorScheme.primary` and its content equals `colorScheme.onPrimary` of that theme

#### Scenario: Pending operator
- **WHEN** `2` and `+` are pressed
- **THEN** the add key is shown selected and the other operators are not

#### Scenario: Roles resolve
- **WHEN** each role is resolved in light and dark themes
- **THEN** it returns Even token colors and none is transparent

### Requirement: Contrast
The text of every key role and of the display SHALL have a contrast ratio of at least 4.5 to 1 against its container in both themes, computed from the resolved colors.

#### Scenario: Computed
- **WHEN** the contrast test evaluates all role pairs
- **THEN** every ratio is at least 4.5

### Requirement: Touch and labels
Every key SHALL be at least 48 dp by 48 dp, SHALL have a content description that says what it does (for example "square root", "memory add"), and the display SHALL expose its text for screen readers as one element.

#### Scenario: Instrumented
- **WHEN** the Compose test finds all keys of the scientific screen
- **THEN** each has height and width of at least 48 dp and a non-empty description

### Requirement: Display fitting
The primary text SHALL shrink to fit its line down to a readable minimum and then scroll horizontally, never wrap or clip digits; tabular numerals SHALL be used.

#### Scenario: Long number
- **WHEN** 16 digits are entered on a 360 dp wide screen
- **THEN** all digits are visible on one line
