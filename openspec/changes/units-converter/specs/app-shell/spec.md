# Spec Delta

## MODIFIED Requirements

### Requirement: Modes offered
The app SHALL offer Standard, Scientific, Programmer and Converter modes and no others in this version, and SHALL open in the mode last used (default Standard). The display name SHALL stay `Calculator`.

#### Scenario: Switch
- **WHEN** the user picks Scientific in the mode switcher
- **THEN** the scientific keypad is shown, memory is kept and the history list of the scientific mode is shown

#### Scenario: Programmer remembered
- **WHEN** Programmer is picked and the app is restarted
- **THEN** it opens in Programmer mode in decimal with a 64-bit word

#### Scenario: Converter remembered
- **WHEN** Converter is picked and the app is restarted
- **THEN** it opens in Converter mode
