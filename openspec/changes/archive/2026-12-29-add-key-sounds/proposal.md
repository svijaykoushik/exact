# Proposal

## Why

Some desk calculators can beep or play notes as keys are pressed. The app only vibrates. Offering sound as an opt-in gives audible confirmation, and a playful musical mode, to people who want it.

## What Changes

- A **Key sounds** setting in the navigation drawer with three choices: Off (default), Beep and Music. It is remembered between launches.
- Beep: every sounding control plays the same short beep.
- Music: digits play notes, `+ − × ÷` and `=` play their own sounds, destructive actions play a falling tone, and every other control plays a soft click.
- Sounds play on the media volume, so they are heard even when the phone is on silent.
- Sounds are computed by the app. No shipped sound files, permissions or new libraries.
- Vibration is unchanged.

## Capabilities

### New Capabilities
- `key-sounds`: the setting, what each control sounds like, and when the app stays silent.

### Modified Capabilities
- `app-shell`: the drawer additionally lists the Key sounds choices.

## Impact

- `app` module only: a new `sounds` package, the drawer, `CalcKey`, the click wrapper used by all controls (`haptics/Pulsing.kt`), `MainActivity`, the preferences and strings.
- `calc-core`, `calc-units` and the calculation semantics are untouched.
- Key sounds are not ported from microsoft/calculator; this is an addition of this app.
