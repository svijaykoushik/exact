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
The app SHALL provide a modal navigation drawer on the left, opened by a menu button at the top left of the top bar, at every window width, and it SHALL NOT dock permanently. The top bar SHALL show the menu button, the name of the current mode, and a `Beta` badge next to the title when Programmer mode is active.

#### Scenario: Open the drawer
- **WHEN** the user touches the menu button
- **THEN** the drawer slides in from the left over the calculator, listing the four active modes, the coming-soon roadmap entries, the open-source licenses, and the project link, with the current mode marked selected

#### Scenario: Wide window
- **WHEN** the window is 840 dp wide
- **THEN** the drawer is still hidden until the menu button is touched, and the history panel is docked as before

#### Scenario: Top bar
- **WHEN** Scientific mode is shown
- **THEN** the top bar shows the menu button and the text for Scientific, and no segmented mode selector or overflow button

#### Scenario: Top bar in Programmer mode
- **WHEN** Programmer mode is shown
- **THEN** the top bar shows the menu button, the text for Programmer, and a `Beta` badge

### Requirement: Drawer contents
The drawer SHALL list Standard, Scientific, Programmer (marked with a `Beta` badge), and a muted non-clickable Date calculator entry (marked with a `Coming soon` badge) under a Calculator heading. Under a Converter heading, it SHALL list Unit converter and a muted non-clickable Currency entry (marked with a `Coming soon` badge). It SHALL mark the current active mode as selected, list Off, Beep and Music under a Key sounds heading, and offer Open-source licenses followed by a GitHub project link (with an optional GitHub icon) below a divider.

#### Scenario: Entries
- **WHEN** the drawer is open
- **THEN** the Calculator heading is followed by Standard, Scientific, Programmer (with `Beta` badge), and Date calculator (muted, with `Coming soon` badge); the Converter heading by Unit converter and Currency (muted, with `Coming soon` badge); the Key sounds heading by Off, Beep and Music; and a divider by Open-source licenses and the GitHub project link

#### Scenario: Choosing a key sound
- **WHEN** the user picks Beep under Key sounds
- **THEN** Beep is marked and announced as selected, and the drawer stays open on the same mode

### Requirement: Drawer actions
Choosing an active mode in the drawer SHALL close the drawer and switch to that mode. Coming-soon entries (`Date calculator`, `Currency`) SHALL be non-clickable and SHALL NOT switch modes or close the drawer. Choosing Open-source licenses SHALL close the drawer and show the licenses screen. Choosing the GitHub project link SHALL close the drawer and open the project repository URL (`https://github.com/svijaykoushik/exact`) in a browser or external handler. The system back action SHALL close an open drawer before it does anything else. Every drawer entry SHALL have a spoken description and, for an active mode, announce whether it is selected.

#### Scenario: Pick a mode
- **WHEN** the drawer is open and the user picks Unit converter
- **THEN** the drawer closes and the converter is shown

#### Scenario: Coming-soon entry is non-clickable
- **WHEN** the drawer is open and the user taps Date calculator or Currency
- **THEN** the drawer stays open and the active mode does not change

#### Scenario: Open project link
- **WHEN** the drawer is open and the user chooses the GitHub project link
- **THEN** the drawer closes and an external view intent is launched for `https://github.com/svijaykoushik/exact`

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

### Requirement: Scientific OG keypad layout
On both narrow and wide (`>= 600 dp`) windows, Scientific mode SHALL present the upstream 5-column by 7-row keypad grid with `mod` (and without `%`), smart `CE`/`C`, Unicode mathematical notation labels (`2ⁿᵈ`, `¹⁄ₓ`, `²√x`/`³√x`, `xʸ`/`ʸ√x`, `10ˣ`/`2ˣ`, `eˣ`), and `2ⁿᵈ` alternate functions in the left column and root/power positions. Wide windows SHALL dock the History/Memory panel beside the 5×7 keypad.

#### Scenario: Scientific 5x7 grid rows
- **WHEN** Scientific mode is shown on a narrow or wide window
- **THEN** the keypad displays the 5×7 grid with `2ⁿᵈ, π, e, CE/C, ⌫` on row 1, `x², ¹⁄ₓ, |x|, exp, mod` on row 2, `²√x, (, ), n!, ÷` on row 3, digits `7–9`, `4–6`, `1–3` with `×`, `−`, `+` on rows 4–6, and `ln, ±, 0, ., =` on row 7

#### Scenario: Second function toggle updates grid keys
- **WHEN** the user toggles `2ⁿᵈ` in Scientific mode
- **THEN** the left-column and root/power keys switch to `x³`, `³√x`, `ʸ√x`, `2ˣ`, `logᵧx`, and `eˣ`

### Requirement: Scientific angle, F-E, and flyout controls
Above the 5×7 Scientific keypad, the screen SHALL display the angle-mode cycle button (`DEG` / `RAD` / `GRAD`) and `F-E` toggle, the `MemoryBar`, and two flyout triggers (`Trigonometry` and `ƒunctions`). Opening `Trigonometry` SHALL present `2ⁿᵈ`, `hyp`, and the 6 trigonometric functions (`sin`, `cos`, `tan`, `sec`, `csc`, `cot`, updated for `2ⁿᵈ` and `hyp`). Opening `ƒunctions` SHALL present `⌊x⌋`, `⌈x⌉`, `rand`, and `dms`.

#### Scenario: Trigonometry flyout dispatches trig functions
- **WHEN** the user opens the `Trigonometry` flyout, toggles `hyp`, and presses `sin`
- **THEN** `Key.Sinh` is dispatched to the session

#### Scenario: Function flyout dispatches number functions
- **WHEN** the user opens the `Function` flyout and presses `⌊x⌋`
- **THEN** `Key.Floor` is dispatched to the session

### Requirement: Copy and paste
Long-pressing the display SHALL offer copy of the primary text as an ASCII-digit value and paste of the clipboard through the session's validation; a rejected paste SHALL give a brief, non-blocking message.

#### Scenario: Copy
- **WHEN** the display shows `1,234` and copy is chosen
- **THEN** the clipboard text is `1234`

### Requirement: Locale and theme
The app SHALL build its `LocalizationSettings` from the device's formatting locale (`Locale.Category.FORMAT`) using Android ICU formatting data (including secondary grouping such as `3;2;0`), SHALL refresh `LocalizationSettings` when the device's formatting locale changes across configuration changes without resetting calculation state, and SHALL follow the system light or dark theme through `EvenTheme`. The existing licenses screen SHALL remain reachable, from the navigation drawer.

#### Scenario: Licenses
- **WHEN** the user opens the navigation drawer and chooses open-source licenses
- **THEN** the Microsoft MIT notice is shown

#### Scenario: Indian grouping from formatting locale
- **WHEN** the device formatting locale is `en-IN`
- **THEN** `LocalizationSettings` uses `.` as decimal separator, `,` as group separator, and `3;2;0` grouping so `100000` displays as `1,00,000`

#### Scenario: Format locale differs from display locale
- **WHEN** the device display locale is `en-US` and the formatting locale (`Locale.Category.FORMAT`) is `de-DE`
- **THEN** the calculator and unit converter use `,` as the decimal separator and `.` as the group separator

#### Scenario: Formatting locale changes while ViewModel is alive
- **WHEN** the device formatting locale changes and the activity recreates
- **THEN** the calculator and unit converter update their displayed separators and grouping while preserving active calculation, memory, and history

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
In Standard mode, the unary operators `¹⁄ₓ`, `x²`, `²√x` and the memory operations (`MC`, `MR`, `M+`, `M-`, `MS`, and `M` on narrow windows) SHALL be placed in a single horizontally scrollable action bar above the 5x4 keypad instead of a separate `MemoryBar` and 6th keypad row. Programmer mode SHALL keep its existing `MemoryBar` and keypad unchanged, and Scientific mode SHALL keep its `MemoryBar` above the OG Scientific controls.

#### Scenario: Standard action bar items
- **WHEN** Standard mode is shown on a narrow window
- **THEN** `¹⁄ₓ`, `x²`, `²√x`, `MC`, `MR`, `M+`, `M-`, `MS`, and `M` are reachable in the horizontally scrollable action bar above the 5x4 grid

#### Scenario: Scientific and Programmer modes unchanged
- **WHEN** Scientific or Programmer mode is shown
- **THEN** the standard `MemoryBar` is displayed above the mode's controls
