# Spec Delta

## MODIFIED Requirements

### Requirement: Modes offered
The app SHALL offer Standard, Scientific and Programmer modes and no others in this version, and SHALL open in the mode last used (default Standard). The display name SHALL stay `Calculator`.

#### Scenario: Switch
- **WHEN** the user picks Scientific in the mode switcher
- **THEN** the scientific keypad is shown, memory is kept and the history list of the scientific mode is shown

#### Scenario: Programmer remembered
- **WHEN** Programmer is picked and the app is restarted
- **THEN** it opens in Programmer mode in decimal with a 64-bit word

### Requirement: Panels
History and memory SHALL be shown in a bottom sheet on narrow windows and in a docked panel on windows 600 dp wide or more. History items SHALL show expression and result and can be selected, deleted, and cleared; memory items SHALL offer clear, add and subtract per item and clear all. In Programmer mode there SHALL be no history control and no history panel; memory is unchanged.

#### Scenario: Wide window
- **WHEN** the window is 840 dp wide
- **THEN** the history panel is docked beside the calculator, not a sheet

#### Scenario: Programmer has no history
- **WHEN** Programmer mode is shown on a narrow or wide window
- **THEN** no history button or panel is present and the memory controls are

## ADDED Requirements

### Requirement: Programmer controls
The programmer screen SHALL show a radix selector with the four renderings of the value (the selected radix marked), a word-size selector (64, 32, 16, 8 bits), the programmer keypad with hexadecimal digits and bit operations, and a bit-flip panel with one toggle per bit of the word size, grouped by four, most significant first. Digit keys not valid in the radix SHALL be shown disabled. Every control SHALL have a spoken description, and the bit toggles SHALL announce their position and value.

#### Scenario: Radix selection
- **WHEN** the user selects hexadecimal
- **THEN** the hexadecimal rendering is marked selected, A to F are enabled, and the primary text is shown in hexadecimal

#### Scenario: Bit toggle
- **WHEN** the user touches the toggle of bit 0 with the value `0`
- **THEN** the primary text is `1` and that toggle is shown set

#### Scenario: Byte word
- **WHEN** the byte word size is selected
- **THEN** the bit panel shows eight toggles
