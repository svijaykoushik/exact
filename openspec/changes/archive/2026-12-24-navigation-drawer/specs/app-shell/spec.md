## ADDED Requirements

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

## MODIFIED Requirements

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

### Requirement: Locale and theme
The app SHALL build its `LocalizationSettings` from the device's primary locale and SHALL follow the system light or dark theme through `EvenTheme`. The existing licenses screen SHALL remain reachable, from the navigation drawer.

#### Scenario: Licenses
- **WHEN** the user opens the navigation drawer and chooses open-source licenses
- **THEN** the Microsoft MIT notice is shown
