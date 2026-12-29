# Tasks

## 1. Haptics component

- [x] 1.1 Add the `Haptics` interface, composition local and Android implementation, the `VIBRATE` permission, and provide it in `MainActivity`; verify unit tests cover the decision to vibrate (setting off, no vibrator, API level) and `assembleDebug` succeeds

## 2. Keys

- [x] 2.1 Map `KeyRole` to a pattern in `CalcKey` and `ActionChip`, with the backspace and `MC` overrides; verify a unit test covers every role and Compose tests with a recording fake cover `7`, `+`, `C`, `CE`, backspace, `MS`, `MC`, the Trig flyout, swap, a bit toggle, a disabled `MR` and a drag on the action bar

## 3. Other controls

- [x] 3.1 Add the pulse (buzz for delete and clear) to the history button, history and memory panels, tabs, converter pickers, radix, word size, Copy and Paste; verify Compose tests with the recording fake cover each group, and that navigation and a plain tap on the display stay silent

## 4. Device check

- [x] 4.1 On the phone, confirm the tick and the buzz are clearly different while typing quickly and tune the timings; record the chosen values in design.md
- [x] 4.2 On the phone, confirm nothing vibrates with the system touch feedback off, and that it returns when turned on
