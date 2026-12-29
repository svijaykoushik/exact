# Spec Delta

## MODIFIED Requirements

### Requirement: Drawer contents
The drawer SHALL list Standard, Scientific and Programmer under a Calculator heading, and the unit converter, named Unit converter, under a Converter heading, which leaves room for further converters. It SHALL mark the current mode as selected, list Off, Beep and Music under a Key sounds heading, and offer the open-source licenses below a divider.

#### Scenario: Entries
- **WHEN** the drawer is open
- **THEN** the Calculator heading is followed by Standard, Scientific and Programmer, the Converter heading by Unit converter, the Key sounds heading by Off, Beep and Music, and a divider by the open-source licenses

#### Scenario: Choosing a key sound
- **WHEN** the user picks Beep under Key sounds
- **THEN** Beep is marked and announced as selected, and the drawer stays open on the same mode
