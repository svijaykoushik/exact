# app-shell Specification

## Purpose

The Android shell around the calculator: activity, state holder, navigation between Standard and Scientific, panels, clipboard and licenses.

## Requirements

### Requirement: Modes offered
The app SHALL offer Standard, Scientific, Programmer and Converter modes and no others in this version, chosen from the navigation drawer, and SHALL open in the mode last used (default Standard). The display name SHALL stay `Calculator`.

#### Scenario: Switch
- **WHEN** the user picks Scientific in the navigation drawer
- **THEN** the scientific keypad is shown, memory is kept and the history list of the scientific mode is shown

#### Scenario: Programmer remembered
- **WHEN** Programmer is picked and the app is restarted
- **THEN** it opens in Programmer mode in decimal with a 64-bit word

#### Scenario: Converter remembered
- **WHEN** Converter is picked and the app is restarted
- **THEN** it opens in Converter mode

### Requirement: Navigation drawer
The app SHALL provide a modal navigation drawer on the left, opened by a menu button at the top left of the top bar, at every window width, and it SHALL NOT dock permanently. The top bar SHALL show the menu button and the name of the current mode.

#### Scenario: Open the drawer
- **WHEN** the user touches the menu button
- **THEN** the drawer slides in from the left over the calculator, listing the four modes and the open-source licenses, with the current mode marked selected

#### Scenario: Wide window
- **WHEN** the window is 840 dp wide
- **THEN** the drawer is still hidden until the menu button is touched, and the history panel is docked as before

#### Scenario: Top bar
- **WHEN** Scientific mode is shown
- **THEN** the top bar shows the menu button and the text for Scientific, and no segmented mode selector or overflow button

### Requirement: Drawer contents
The drawer SHALL list Standard, Scientific and Programmer under a Calculator heading, and the unit converter, named Unit converter, under a Converter heading, which leaves room for further converters. It SHALL mark the current mode as selected and offer the open-source licenses below a divider.

#### Scenario: Entries
- **WHEN** the drawer is open
- **THEN** the Calculator heading is followed by Standard, Scientific and Programmer, the Converter heading by Unit converter, and a divider by the open-source licenses

### Requirement: Drawer actions
Choosing a mode in the drawer SHALL close the drawer and switch to that mode. Choosing the open-source licenses SHALL close the drawer and show the licenses screen. The system back action SHALL close an open drawer before it does anything else. Every drawer entry SHALL have a spoken description and, for a mode, announce whether it is selected.

#### Scenario: Pick a mode
- **WHEN** the drawer is open and the user picks Unit converter
- **THEN** the drawer closes and the converter is shown

#### Scenario: Back closes the drawer
- **WHEN** the drawer is open and the user performs the back action
- **THEN** the drawer closes and the app stays on the same mode and screen

#### Scenario: Dismiss
- **WHEN** the drawer is open and the user touches the scrim
- **THEN** the drawer closes and the mode is unchanged

### Requirement: State survives configuration changes
The calculation, memory and history SHALL survive rotation, window resizing and dark-theme changes, held by a state holder scoped to the activity; they MAY be lost when the process is killed.

#### Scenario: Rotate
- **WHEN** `12+3` is entered and the device is rotated
- **THEN** the display still shows `12 +` and `3`

### Requirement: Panels
History and memory SHALL be shown in a bottom sheet on narrow windows and in a docked panel on windows 600 dp wide or more. History items SHALL show expression and result and can be selected, deleted, and cleared; memory items SHALL offer clear, add and subtract per item and clear all. In Programmer mode there SHALL be no history control and no history panel; memory is unchanged.

#### Scenario: Wide window
- **WHEN** the window is 840 dp wide
- **THEN** the history panel is docked beside the calculator, not a sheet

#### Scenario: Programmer has no history
- **WHEN** Programmer mode is shown on a narrow or wide window
- **THEN** no history button or panel is present and the memory controls are

### Requirement: Scientific function groups
On narrow windows the scientific keypad SHALL show the function keys in named groups (Algebra, Trig, Numbers) as tab-like components, shown as symbols with spoken descriptions, below the keys they switch and under a fixed row of 2nd, pi, e and the parentheses. Touching a tab SHALL slide its group in. On windows 600 dp wide or more all groups SHALL be shown at once. Every key of every group SHALL stay in the accessibility tree.

#### Scenario: Tab selects a group
- **WHEN** the user touches the Trig tab
- **THEN** the trigonometric keys slide in and the Trig tab is selected

### Requirement: Keys within reach of the thumb
In the scientific keypad, the 5×4 numeric block SHALL use the same key layout as Standard mode (`CE`/`C`, `⌫`, `%`, `÷` on row 1; `7`, `8`, `9`, `×` on row 2; `4`, `5`, `6`, `−` on row 3; `1`, `2`, `3`, `+` on row 4; `±`, `0`, `.`, `=` on row 5), anchored to the right edge on windows 600 dp wide or more and at the bottom on narrow windows. `CE` and `C` SHALL share the smart toggle behavior of Standard mode (`CE` when `canClearEntry == true`, otherwise `C`).

#### Scenario: Bottom row
- **WHEN** the scientific keypad is shown
- **THEN** the 5×4 numeric block has `CE`/`C`, `⌫`, `%`, `÷` on its top row and `±`, `0`, `.`, `=` on its bottom row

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
The app SHALL build its `LocalizationSettings` from the device's primary locale and SHALL follow the system light or dark theme through `EvenTheme`. The existing licenses screen SHALL remain reachable, from the navigation drawer.

#### Scenario: Licenses
- **WHEN** the user opens the navigation drawer and chooses open-source licenses
- **THEN** the Microsoft MIT notice is shown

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

### Requirement: Standard 5x4 keypad layout
In Standard mode, the keypad SHALL use a 5x4 grid with the fifth row from the bottom holding `CE/C`, `Backspace`, `%`, and `÷` in that order from left to right, and the right-most column holding `÷`, `×`, `−`, `+`, and `=` from top to bottom.

#### Scenario: Standard grid rows
- **WHEN** Standard mode is shown
- **THEN** row 5 from the bottom contains `CE/C`, `Backspace`, `%`, and `÷` in order, rows 4 to 2 contain digits `7–9`, `4–6`, `1–3` with `×`, `−`, `+` on the right, and row 1 contains `±`, `0`, decimal separator, and `=`

### Requirement: Smart CE/C toggle in Standard mode
In Standard mode, `CE` and `C` SHALL be combined into a single key on row 5 from the bottom. When the session reports an active entry (`canClearEntry == true`), the key SHALL display `CE`, announce Clear Entry, and dispatch `Key.ClearEntry`. When no active entry is present or the calculator is in an error state, the key SHALL display `C`, announce Clear, and dispatch `Key.Clear`.

#### Scenario: Active entry shows CE and clears only the entry
- **WHEN** `1`, `2`, `+`, `3`, `4` are pressed in Standard mode
- **THEN** the smart clear key displays `CE`, and pressing it clears the entry to `0` while keeping `12 + ` in the expression and switching the key to `C`

#### Scenario: Cleared or error state shows C
- **WHEN** `1 / 0 =` produces an error in Standard mode
- **THEN** the smart clear key displays `C`, and pressing it clears the error and resets the expression

### Requirement: Standard scrollable action bar
In Standard mode, the unary operators `1/x`, `x²`, `√` and the memory operations (`MC`, `MR`, `M+`, `M-`, `MS`, and `M` on narrow windows) SHALL be placed in a single horizontally scrollable action bar above the 5x4 keypad instead of a separate `MemoryBar` and 6th keypad row. Scientific and Programmer modes SHALL keep their existing `MemoryBar` and keypads unchanged.

#### Scenario: Standard action bar items
- **WHEN** Standard mode is shown on a narrow window
- **THEN** `1/x`, `x²`, `√`, `MC`, `MR`, `M+`, `M-`, `MS`, and `M` are reachable in the horizontally scrollable action bar above the 5x4 grid

#### Scenario: Scientific and Programmer modes unchanged
- **WHEN** Scientific or Programmer mode is shown
- **THEN** the standard `MemoryBar` and existing mode keypads are displayed as before
