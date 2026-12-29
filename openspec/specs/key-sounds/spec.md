# key-sounds Specification

## Purpose

Lets the user choose to hear their key presses, either as a plain beep or as musical notes, independently of vibration.

## Requirements

### Requirement: Key sounds setting
The app SHALL offer the key sound choices Off, Beep and Music, SHALL default to Off, and SHALL keep the choice across restarts. A change SHALL apply from the next key press. With Off, the app SHALL play no sound.

#### Scenario: First launch
- **WHEN** the app is started for the first time and the user taps `7`
- **THEN** no sound plays and Off is marked in the drawer

#### Scenario: Remembered
- **WHEN** Music is chosen and the app is restarted
- **THEN** Music is still marked and `1` plays its note

#### Scenario: Turned off again
- **WHEN** Off is chosen after Beep and the user taps a key
- **THEN** no sound plays

### Requirement: Beep sound
With Beep chosen, activating any enabled control that is not navigation SHALL play one short beep, the same for every control.

#### Scenario: Any key
- **WHEN** the user taps `7`, `+`, `=` and `C`
- **THEN** each plays the same beep

### Requirement: Digit notes
With Music chosen, the digit keys of every mode SHALL play: `1` C5, `2` D5, `3` E5, `4` F5, `5` G5, `6` A5, `7` B5, `8` C6, `9` D6 and `0` G4.

#### Scenario: A scale
- **WHEN** the user taps `1` to `9` in order
- **THEN** nine rising notes of the C major scale play, from C5 to D6

#### Scenario: Converter digits
- **WHEN** the user taps `5` in the converter
- **THEN** G5 plays, as in the calculator modes

### Requirement: Operator and equals sounds
With Music chosen, `+` SHALL play C5 with E5, `−` A4 with C5, `×` D5 with F5 and `÷` E5 with G5, each pair together. `=` SHALL play C5, E5, G5 and C6 as a quick rising chime.

#### Scenario: A calculation
- **WHEN** the user taps `2`, `×`, `3` and `=`
- **THEN** D5, the `×` chord, E5 and the chime play

### Requirement: Destructive and other controls
With Music chosen, the controls that give a long buzz under `haptic-feedback` SHALL play a falling tone, and every other sounding control SHALL play one soft click.

#### Scenario: Clear
- **WHEN** the user taps `C`, `CE` or `MC`
- **THEN** the falling tone plays

#### Scenario: Other keys
- **WHEN** the user taps backspace, a hexadecimal letter, the decimal separator or `√`
- **THEN** each plays the soft click

### Requirement: Silent cases
The app SHALL NOT play a sound for navigation (the menu button, drawer entries including the Key sounds choices, the licenses Back button), for disabled controls, for scrolling or swiping, for a plain tap on the display, or for input that is not a touch on a control.

#### Scenario: Choosing a sound
- **WHEN** the user picks Music in the drawer
- **THEN** nothing plays

#### Scenario: Disabled key
- **WHEN** the user taps `MR` while memory is empty
- **THEN** nothing plays

### Requirement: Media volume
Key sounds SHALL play as media audio: the media volume sets their loudness, and the ringer's silent mode does not mute them. While Beep or Music is chosen, the volume buttons SHALL adjust the media volume when the app is in front. Key sounds SHALL NOT pause or lower audio from other apps.

#### Scenario: Phone on silent
- **WHEN** the ringer is silent, the media volume is up, Beep is chosen and a key is tapped
- **THEN** the beep is heard

#### Scenario: Music in the background
- **WHEN** another app is playing music and a key is tapped
- **THEN** the key sound plays and the music continues

### Requirement: Independent of vibration
The key sound choice and the system touch-feedback setting SHALL NOT affect each other. A sound that cannot be played SHALL NOT stop the key from acting.

#### Scenario: Touch feedback off
- **WHEN** system touch feedback is off, Beep is chosen and a key is tapped
- **THEN** the beep plays and nothing vibrates

#### Scenario: Audio unavailable
- **WHEN** the device cannot play the sound and a key is tapped
- **THEN** the key acts and no error occurs
