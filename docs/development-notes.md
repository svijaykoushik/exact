# Development Notes

Specialized device workarounds and local dependency instructions for contributors building and testing Exact.

## Instrumented tests on MIUI / Xiaomi devices

`./gradlew :app:connectedDebugAndroidTest` uninstalls the APKs after each run, which resets MIUI background-popup permissions (`10021` / `SYSTEM_ALERT_WINDOW`) and causes Activity-launching tests to hang waiting for focus. To run instrumented tests reliably on MIUI:

1. Build and install the APKs (accepting the on-device "Install via USB" prompt if shown):
   ```sh
   adb install -r -t app/build/outputs/apk/debug/app-debug.apk
   adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
   ```
2. Grant background pop-up and overlay permissions for both packages:
   ```sh
   adb shell appops set io.github.svijaykoushik.exact 10021 allow
   adb shell appops set io.github.svijaykoushik.exact SYSTEM_ALERT_WINDOW allow
   adb shell appops set io.github.svijaykoushik.exact.test 10021 allow
   adb shell appops set io.github.svijaykoushik.exact.test SYSTEM_ALERT_WINDOW allow
   ```
   **Every reinstall resets this.** After the last install, grant it again and check that `adb shell appops get io.github.svijaykoushik.exact 10021` says `allow`; otherwise the run stalls on the home screen.
3. Run via `am instrument`:
   ```sh
   adb shell am instrument -w -e timeout_msec 60000 io.github.svijaykoushik.exact.test/androidx.test.runner.AndroidJUnitRunner
   ```

## Testing an unpublished local `even-design-system` checkout

If you are testing an unpublished local checkout of `even-design-system`, publish it to Maven Local from that repository:

```sh
./gradlew :design-system:publishToMavenLocal
```

Then add `mavenLocal { content { includeGroup("io.github.svijaykoushik") } }` to the repositories block in `settings.gradle.kts` locally (do not commit this change).
