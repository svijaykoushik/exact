# Proposal

## Why

Key presses give no physical confirmation, and a destructive action feels the same as typing a number. A tick for
ordinary actions and a long buzz for destructive ones answers both.

## What Changes

- Every enabled control except navigation (menu button, drawer items, licenses Back) vibrates when its tap registers, with one of two patterns:
  - **tap** (short tick): everything that does not destroy something, including backspace and functions.
  - **destructive** (long buzz): `C`, `CE`, `MC`, deleting or clearing history, and clearing memory entries.
- The vibration follows the phone's touch-feedback setting. There is no switch inside the app.
- The app declares the `VIBRATE` permission (granted at install, no prompt).

## Capabilities

### New Capabilities
- `haptic-feedback`: which controls vibrate, with which of the two patterns, and when they stay silent.

### Modified Capabilities
- *(none)*

## Impact

- `app/src/main/AndroidManifest.xml`: adds `android.permission.VIBRATE`.
- `app/src/main/java/com/even/calculator/`: a small haptics component, `design/CalcKey.kt` (`CalcKey`,
  `ActionChip`), and the click handlers of the non-key controls.
- Unit and Compose tests. No new library dependency; `calccore` is not touched.
