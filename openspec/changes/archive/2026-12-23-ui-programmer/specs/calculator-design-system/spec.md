# Spec Delta

## ADDED Requirements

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
