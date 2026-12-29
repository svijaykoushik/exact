# haptic-feedback Specification

## Purpose

Gives physical confirmation of touches, and tells destructive actions apart from ordinary ones.

## Requirements

### Requirement: Ordinary actions give a short tick
Activating any enabled control that is neither destructive nor navigation SHALL produce one short pulse. This includes digits, operators, functions, `=`, backspace, the memory keys other than `MC`, toggles, flyouts, pickers, tabs, Copy and Paste.

#### Scenario: Number, operator and function
- **WHEN** the user taps `7`, `+` and `x²`
- **THEN** each tap produces one short pulse

#### Scenario: Backspace
- **WHEN** the user taps backspace
- **THEN** one short pulse is produced

### Requirement: Destructive actions give a long buzz
Activating `C`, `CE`, `MC`, a history delete or clear button, or a memory entry clear or clear-all button SHALL produce one long pulse, clearly longer than the tick.

#### Scenario: Clear
- **WHEN** the user taps `C` or `CE`
- **THEN** one long pulse is produced

#### Scenario: Clearing memory or history
- **WHEN** the user taps `MC`, deletes a history entry or clears all memory
- **THEN** one long pulse is produced

### Requirement: Silent cases
The app SHALL NOT vibrate for navigation (the menu button, drawer items, the licenses Back button), for disabled controls, for scrolling or swiping, for a plain tap on the display, or for input that is not a touch on a control.

#### Scenario: Navigation
- **WHEN** the user opens the drawer and picks a mode or the licenses, or goes back from the licenses
- **THEN** nothing vibrates

#### Scenario: Disabled key
- **WHEN** the user taps `MR` while memory is empty
- **THEN** nothing vibrates

#### Scenario: Scrolling the action bar
- **WHEN** the user drags the Standard action bar, starting on a key
- **THEN** nothing vibrates

### Requirement: System touch-feedback setting
The app SHALL NOT vibrate when the phone's touch-feedback setting is off, and SHALL work normally on a device without a vibrator.

#### Scenario: Setting off
- **WHEN** touch feedback is off in the system settings and the user taps a key
- **THEN** the key acts and nothing vibrates

#### Scenario: No vibrator
- **WHEN** the device has no vibrator and the user taps a key
- **THEN** the key acts and no error occurs
