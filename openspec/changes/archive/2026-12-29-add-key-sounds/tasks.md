# Tasks

## 1. Sounds

- [x] 1.1 Add the `Sound` set, its note frequencies and the sample synthesis in a `sounds` package; verify with JVM tests for every frequency in the spec, buffer length, fade to zero and no overflow of chords
- [x] 1.2 Add the `SoundPool` player for Off, Beep and Music with release on change and ignored failures; verify with JVM tests of which sounds each setting builds and plays

## 2. Hook into controls

- [x] 2.1 Pass a `Sound` through `pulsing()`, `CalcKey` and `ActionChip`, with digit, operator and equals sounds for calculator and converter keys; verify with an instrumented test using a recording player, covering the spec's digit, operator, destructive, click and silent scenarios, and that `HapticsFlowTest` still passes

## 3. Setting

- [x] 3.1 Store the choice in preferences, default Off; verify with a JVM or instrumented test that it survives a new view model
- [x] 3.2 Add the Key sounds entries and strings to the drawer; verify with an instrumented test that the three entries show, the choice is marked, the drawer stays open and nothing plays
- [x] 3.3 Provide the player in `MainActivity` and set the volume buttons to media while sounds are on; verify `./gradlew assembleDebug` succeeds and the volume buttons behave so on the device
- [x] 3.4 Mention key sounds in `README.md`; verify the text matches the spec

## 4. On the device

- [x] 4.1 Check by ear: no noticeable delay, fast typing stays clean, silent mode, background music continues, and the choice survives a restart; record the phone and Android version. Checked on Xiaomi M2010J19SI, Android 12: delay, fast typing, silent mode and background music by ear; volume keys and the restart over adb
