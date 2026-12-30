# unit-converter-screen Specification

## Purpose

The converter screen of the app: how the user picks a category and units, enters a value, and reads the result, using the Even Design System tokens only.

## Requirements

### Requirement: Converter layout
The screen SHALL show a category control, a from field with its unit picker, a to field with its unit picker, a swap control and a numeric keypad. The category control and both unit pickers SHALL be styled as rounded pill triggers with a visible border/surface and an inverted-triangle (`▾`) dropdown indicator (consistent with Scientific mode's `Trigonometry ▾` and `ƒunctions ▾` triggers) that highlight when their menu is open. The to field SHALL be read-only and update as the user types.

#### Scenario: Open
- **WHEN** the Converter mode is opened for the first time
- **THEN** the default category is shown with `0` in both fields and its default units

#### Scenario: Dropdown pill affordance
- **WHEN** the Converter mode is shown
- **THEN** the category trigger and both unit triggers render as pill buttons with the `▾` indicator and open their selection menus when tapped

#### Scenario: Type
- **WHEN** the user types `25` on the keypad
- **THEN** the from field shows `25` and the to field shows its conversion

### Requirement: Grouped display
The screen SHALL show the engine's ungrouped text with digit grouping and separators of the current locale, as the calculator display does, and SHALL accept the locale's decimal separator on the keypad as the engine's decimal.

#### Scenario: Grouping
- **WHEN** the engine text is `1000` in a locale with comma grouping
- **THEN** the field shows `1,000`

### Requirement: Selection
Choosing a category SHALL replace the unit lists and set the default units. Choosing a unit SHALL keep the entered value and recompute. The choice of category and units SHALL survive rotation.

#### Scenario: Rotate
- **WHEN** Temperature, Celsius to Fahrenheit and `100` are set and the device is rotated
- **THEN** the same selection and values are shown

### Requirement: Accessibility and theme
Every control SHALL have a spoken description; both fields SHALL announce value and unit; text and colors SHALL come from Even tokens with contrast met in light and dark.

#### Scenario: Spoken field
- **WHEN** TalkBack focuses the from field showing `25` in Meter
- **THEN** it reads the value and the unit name

### Requirement: No history or memory
The Converter mode SHALL show no history and no memory controls.

#### Scenario: Controls hidden
- **WHEN** the Converter mode is shown
- **THEN** no history button, memory button or panel is present
