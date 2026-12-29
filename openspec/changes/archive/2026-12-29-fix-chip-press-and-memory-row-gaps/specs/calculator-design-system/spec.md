# Spec Delta

## ADDED Requirements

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
