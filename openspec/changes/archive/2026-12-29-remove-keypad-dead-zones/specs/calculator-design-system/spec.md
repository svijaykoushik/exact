# Spec Delta

## ADDED Requirements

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
