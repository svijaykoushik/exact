## MODIFIED Requirements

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
