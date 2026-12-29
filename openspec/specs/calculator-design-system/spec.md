# calculator-design-system Specification

## Purpose

The calculator's visual language: tokens and components built on the Even Design System, with accessibility and contrast rules that can be tested.

## Requirements

### Requirement: Built on Even tokens
Calculator colors SHALL come from `EvenTheme.colors` and `MaterialTheme`; the app SHALL NOT define a second palette, type scale or theme. Tokens the design system lacks (spacing, shapes, key sizes, key roles) SHALL live in one app package, and each such gap SHALL be listed in `docs/design-system-gaps.md` for the design system owner.

#### Scenario: No duplicate palette
- **WHEN** the app sources are searched for `Color(0x…)` literals outside previews and tests
- **THEN** there are none, and every color is read from `EvenTheme.colors` or `MaterialTheme.colorScheme`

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

### Requirement: Contrast
The text of every key role and of the display SHALL have a contrast ratio of at least 4.5 to 1 against its container in both themes, computed from the resolved colors.

#### Scenario: Computed
- **WHEN** the contrast test evaluates all role pairs
- **THEN** every ratio is at least 4.5

### Requirement: Touch and labels
Every key SHALL have a touch target of at least 48 dp by 48 dp, SHALL have a content description that says what it does (for example "square root", "memory add"), and the display SHALL expose its text for screen readers as one element.

#### Scenario: Instrumented
- **WHEN** the Compose test finds all keys of the scientific screen
- **THEN** each has height and width of at least 48 dp and a non-empty description

#### Scenario: Action bar chip touch target
- **WHEN** a chip-height button in the Standard action bar is measured
- **THEN** its interactive touch target is at least 48 dp tall and it has a non-empty content description

### Requirement: Display fitting
The primary text SHALL shrink to fit its line down to a readable minimum and then scroll horizontally, never wrap or clip digits; tabular numerals SHALL be used.

#### Scenario: Long number
- **WHEN** 16 digits are entered on a 360 dp wide screen
- **THEN** all digits are visible on one line

### Requirement: Bit and selector components
The bit-flip toggles, the radix selector and the word-size selector SHALL be built from Even tokens with the existing roles (toggle for a set bit and a selected radix or word, function for an unset one), with a visible selected, pressed, focused and disabled state and a minimum touch target of 48 dp. Bit toggles are the one exception: 40 dp wide and 48 dp tall so that eight fit a 360 dp phone, listed in `docs/design-system-gaps.md`.

#### Scenario: Eight toggles fit
- **WHEN** a row of eight bit toggles is laid out in a 360 dp wide window
- **THEN** each toggle is 40 dp wide and none is squeezed to a smaller width

#### Scenario: Set and unset bits
- **WHEN** a set and an unset bit toggle are resolved in the light and dark themes
- **THEN** their containers differ with at least 3:1 contrast and their text meets 4.5:1

#### Scenario: Disabled digit
- **WHEN** binary is selected and the `2` key is resolved
- **THEN** it is drawn disabled and is not clickable but stays in the accessibility tree with its disabled state

### Requirement: Action bar chip height
Keys in the Standard mode horizontally scrollable action bar MAY use a smaller chip-like visual height (for example 36 dp). Their interactive touch target SHALL remain at least 48 dp tall, and that visual height token SHALL be documented in `docs/design-system-gaps.md`.

#### Scenario: Chip is smaller than its touch target
- **WHEN** an action bar key is drawn with a visual height below 48 dp
- **THEN** its touch target is still at least 48 dp tall and the height token is listed in `docs/design-system-gaps.md`

### Requirement: No dead areas in keypad grids
In the calculator, converter and flyout keypad grids, every point from one key to the next, including the gaps and
the area outside a key's rounded corners, SHALL belong to the touch area of one key. A gap SHALL be split at its
middle. The drawn keys SHALL keep their size, spacing and shape.

#### Scenario: Corner tap
- **WHEN** the user taps just inside the rectangular corner of a key, outside its rounded shape
- **THEN** that key is activated

#### Scenario: Gap tap
- **WHEN** the user taps in the gap between two keys, horizontally or vertically, nearer to one of them
- **THEN** the nearer key is activated

#### Scenario: Disabled key
- **WHEN** the user taps anywhere in the cell of a disabled key
- **THEN** no key is activated

#### Scenario: Drawn size unchanged
- **WHEN** two neighbouring keys of a grid are measured as drawn
- **THEN** they are 8 dp apart, as before

### Requirement: A slight drift does not lose a press
When a keypad has nothing to scroll, a press that drifts a short way and is released inside the same key's touch
area SHALL activate that key.

#### Scenario: Drifting tap
- **WHEN** the user presses a key, moves the finger 12 dp vertically within the key and releases, and the screen
  has nothing to scroll
- **THEN** that key is activated

### Requirement: Press feedback stays in the drawn shape
The pressed, focused and hovered feedback of a key or chip SHALL be drawn only inside its rounded shape, also where
its touch area is larger than the shape.

#### Scenario: Pressed chip
- **WHEN** the user holds a finger on a chip of the Standard action bar
- **THEN** nothing around the chip's rounded shape changes, and the inside shows the press

### Requirement: No dead areas in the memory row
In the memory row of Scientific and Programmer mode, every point from one key to the next, including the gaps and
the area outside a key's rounded corners, SHALL belong to the touch area of one key. The drawn keys SHALL keep their
size, spacing and shape.

#### Scenario: Gap tap in the memory row
- **WHEN** the user taps in the gap between two neighbouring keys, nearer to one of them
- **THEN** the nearer key is activated

#### Scenario: Disabled memory key
- **WHEN** memory is empty and the user taps anywhere in the touch area of `MR`
- **THEN** no key is activated
