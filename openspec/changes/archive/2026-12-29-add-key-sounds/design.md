# Design

## Context

Calculator keys, chips and other controls wrap their click in `pulsing()` (`haptics/Pulsing.kt`), which plays a `Pulse` through `LocalHaptics`. Navigation controls do not use it, so it already draws the line the spec needs. It does not know which key was pressed. Settings are kept in the `calculator` `SharedPreferences`. minSdk is 26.

## Goals / Non-Goals

**Goals:** one hook for sound and vibration; note mapping and waveforms testable on the JVM.

**Non-Goals:** user-defined notes or instruments, a volume slider, sound files, a settings screen, sounds for hardware keyboard input.

## Decisions

**Synthesize, then play with `SoundPool`.** Android has no oscillator API, so the app computes 16-bit mono PCM sine samples with a short attack and a fade-out to avoid clicks. `SoundPool` loads from files, so each sound is written to the cache directory as WAV when its setting is applied. Every press is a new stream (up to 8), so fast and repeated presses overlap.
- One static `AudioTrack` per sound, restarted on each press: built first and rejected. On a Xiaomi M2010J19SI (Android 12), 2 of 20 restarts 50 ms apart had played nothing 50 ms later; none were missed at 80 ms and above.
- A streaming `AudioTrack` with our own mixer: needs a writer thread and its lifecycle.
- `ToneGenerator`: fixed telephony tones, no choice of pitch.
- `MediaPlayer`: built for longer media.

**Only build what the chosen setting needs.** Off builds nothing, Beep one sound, Music 17. They are released when the setting changes or the activity is destroyed. A sound that fails to build or play is ignored.

**Extend the existing hook.** `pulsing()` takes a `Sound` next to the `Pulse`. The default follows the pulse (Destructive gives the falling tone, otherwise the click), so only digits, the four operators and `=` pass a sound. In Beep mode the player maps every `Sound` to the beep. A second wrapper around each control was rejected: it would let sound and vibration drift apart.

**Choose the sound by key, not by `KeyRole`.** The operator role also covers controls such as the converter's swap key, which should click.

**`USAGE_MEDIA`, no audio focus.** Predictable volume control, at the price of ignoring silent mode. The sonification stream was rejected because how it follows volume and silent mode differs between phones. No focus request, so other apps' audio is not interrupted. `volumeControlStream` is set to music while sounds are on.

**Setting in the drawer, kept in preferences.** Three radio-style drawer entries. The drawer stays open so the new selection is visible.

## Risks / Trade-offs

- [Sound lags behind the touch; not yet measured] → check on the device.
- [A press before the sounds have loaded is silent] → the files are tiny; check the first press after a restart on the device.
- [Beeps in a quiet room while the phone is silent] → Off by default; stated in the spec.
- [Notes over TalkBack speech] → Off by default.
