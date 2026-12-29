# Design

## Context

See proposal.md for motivation. All keypad keys go through `CalcKey` or `ActionChip`, and each has a `KeyRole`
(`Digit`, `Operator`, `Function`, `Equals`, `Clear`, `Memory`, `Toggle`). Other controls are Material components
with their own click handlers. `minSdk` is 26.

## Goals / Non-Goals

**Goals:** two patterns that differ in length; one place that decides the pattern of a key; testable without a motor.

**Non-Goals:** in-app settings, intensity control, sound, vibration on long press by itself, errors or results.

## Decisions

- **Own `VibrationEffect` pulses, not `performHapticFeedback` constants.** The constants need no permission and
  follow the system setting by themselves, but the phone maker decides how each feels, so two of them may be
  indistinguishable.
- **Length, not rhythm.** One pulse against two was tried first and rejected on the device: the double read as the
  key having been pressed twice. The motor has no amplitude control, so length is what is left.
- **The long buzz marks destructive actions only.** A first split by key group (numbers and operators against
  everything else) was replaced after trying it: the stronger feel belongs to actions that lose something.
  Backspace takes back one digit and gives the tick.
- **Pattern from `KeyRole`.** `Clear` gives the buzz, every other role the tick. Two keys pass their own pattern:
  backspace (tick) and `MC` (buzz). Buttons in the history and memory panels name theirs at the click handler.
- **Navigation stays silent.** The menu button, drawer items and licenses Back add no vibration, as the Material
  components add none for a click: the user is looking at them and the screen change confirms the tap.
- **A `Haptics` interface provided by a composition local**, set in `MainActivity` for the whole UI;
  the default does nothing. Tests provide a recording fake. Calling it from the view models was rejected: they would
  also fire on non-touch input such as paste, and would need an Android service.
- **Fire in the click handler (on release), not on finger-down.** Scrolling the Standard action bar then never
  vibrates, at the cost of feedback a little later than a system keyboard gives.
- **System setting.** API 33 and later: `vibrate(effect, VibrationAttributes.createForUsage(USAGE_TOUCH))`, leaving
  the decision to the system. Below 33: do nothing when `Settings.System.HAPTIC_FEEDBACK_ENABLED` is 0, read at
  each press; vibrate with sonification `AudioAttributes`. Do nothing when there is no vibrator.
- **Timings:** tap 80 ms (raised from 40 ms after use), destructive 120 ms, chosen on the test phone (M2010J19SI, Android 12). 12 ms could not be
  felt there, and 120 ms was easier to tell from the tick than 80 ms.

## Risks / Trade-offs

- [Pulses this short may not be felt on a weak motor] → timings chosen on the device; another motor may need others.
- [The maker's system (MIUI) may treat touch vibration differently] → verify with the setting on and off.
- [On API 33+ the setting is honored by the system, not by app code, so no test here proves it] → device check; the
  available phone runs Android 12, so this path stays unverified until a newer device is available.
- [A new destructive control could be left with the tick] → the flow tests name each destructive control.
