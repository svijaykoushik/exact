# Spec Delta

## Purpose
The Android shell around the calculator: activity, state holder, navigation between Standard and Scientific, panels, clipboard and licenses.

## ADDED Requirements

### Requirement: Modes offered
The app SHALL offer Standard and Scientific modes and no others in this version, and SHALL open in the mode last used (default Standard). The display name SHALL stay `Calculator`.

#### Scenario: Switch
- **WHEN** the user picks Scientific in the mode switcher
- **THEN** the scientific keypad is shown, memory is kept and the history list of the scientific mode is shown

### Requirement: State survives configuration changes
The calculation, memory and history SHALL survive rotation, window resizing and dark-theme changes, held by a state holder scoped to the activity; they MAY be lost when the process is killed.

#### Scenario: Rotate
- **WHEN** `12+3` is entered and the device is rotated
- **THEN** the display still shows `12 +` and `3`

### Requirement: Panels
History and memory SHALL be shown in a bottom sheet on narrow windows and in a docked panel on windows 600 dp wide or more. History items SHALL show expression and result and can be selected, deleted, and cleared; memory items SHALL offer clear, add and subtract per item and clear all.

#### Scenario: Wide window
- **WHEN** the window is 840 dp wide
- **THEN** the history panel is docked beside the calculator, not a sheet

### Requirement: Scientific function groups
On narrow windows the scientific keypad SHALL show the function keys in named groups (Algebra, Trig, Numbers) as tab-like components, shown as symbols with spoken descriptions, below the keys they switch and under a fixed row of 2nd, pi, e and the parentheses. Touching a tab SHALL slide its group in. On windows 600 dp wide or more all groups SHALL be shown at once. Every key of every group SHALL stay in the accessibility tree.

#### Scenario: Tab selects a group
- **WHEN** the user touches the Trig tab
- **THEN** the trigonometric keys slide in and the Trig tab is selected

### Requirement: Keys within reach of the thumb
In the scientific keypad, backspace, clear, clear entry and equals SHALL be in the bottom row of the numeric block, and equals SHALL be as large as the plus key.

#### Scenario: Bottom row
- **WHEN** the scientific keypad is shown
- **THEN** backspace, clear, clear entry and equals are the keys of the row under the digits and plus

### Requirement: Swiping between function groups
A horizontal swipe on the function groups SHALL move to the neighbouring group, and a swipe past the first or last group SHALL stretch elastically and stay on that group.

#### Scenario: Swipe stops at the last group
- **WHEN** the Numbers group is shown and the user swipes toward the next group
- **THEN** the group stretches and returns, and Numbers stays selected

### Requirement: Copy and paste
Long-pressing the display SHALL offer copy of the primary text as an ASCII-digit value and paste of the clipboard through the session's validation; a rejected paste SHALL give a brief, non-blocking message.

#### Scenario: Copy
- **WHEN** the display shows `1,234` and copy is chosen
- **THEN** the clipboard text is `1234`

### Requirement: Locale and theme
The app SHALL build its `LocalizationSettings` from the device's primary locale and SHALL follow the system light or dark theme through `EvenTheme`. The existing licenses screen SHALL remain reachable.

#### Scenario: Licenses
- **WHEN** the user opens the overflow menu and chooses open-source licenses
- **THEN** the Microsoft MIT notice is shown
