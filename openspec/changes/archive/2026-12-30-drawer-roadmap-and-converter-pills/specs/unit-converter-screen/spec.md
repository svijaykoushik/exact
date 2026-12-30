## MODIFIED Requirements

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
