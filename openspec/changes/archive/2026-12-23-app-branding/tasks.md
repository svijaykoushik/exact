## 1. Palette and artwork

- [x] 1.1 `res/values/colors_brand.xml` with the three sampled colours (cream `#E5DECE`, terracotta `#BC5E45`, dark brown `#3B3128`) and the source of the sampling; compare them with the design system's Terracotta, Ink and Surface tokens and write the differences to `docs/design-system-gaps.md`
- [x] 1.2 Vector `ic_launcher_foreground` (silhouette, geometry of the design), vector `ic_launcher_monochrome` (body with display and key holes, even-odd), background colour layer
- [x] 1.3 `mipmap-anydpi/ic_launcher.xml` and `ic_launcher_round.xml` with background, foreground and monochrome; manifest `icon` and `roundIcon`
- [x] 1.4 `docs/third-party-icons.md`: provenance of the artwork (drawn for the project, palette sampled from the reference, no Even or Microsoft logo reproduced)

## 2. Splash screen

- [x] 2.1 Add `androidx.core:core-splashscreen` 1.2.0 to `gradle/libs.versions.toml` and `app`; record the check that it resolves
- [x] 2.2 Splash vectors (light, and the night variant with a cream body), starting theme `Theme.Calculator.Starting` with background colours for light and night, `postSplashScreenTheme` pointing at the app theme
- [x] 2.3 App theme with a night counterpart and a `windowBackground` equal to the design system's light and dark surface; manifest theme; `installSplashScreen()` before `super.onCreate` in `MainActivity` (no keep-on-screen condition, no custom exit animation)

## 3. Tests

- [x] 3.1 JVM resource tests: palette-only colours in the brand drawables and resources, contrast of body against background at least 3:1 (icon, light splash, dark splash), the three layers present in icon and round icon, manifest references, `windowBackground` values equal to `LightEvenColors.surface` and `DarkEvenColors.surface`
- [ ] 3.2 Instrumented test: render the foreground and monochrome layers, every visible pixel inside the 66 dp safe circle, the monochrome layer has transparent holes for the display and keys

## 4. Device verification and wrap-up

- [ ] 4.1 Launcher: screenshot of the home screen with the icon, checked at launcher size; the icon and round icon resolved from the built APK (`aapt2 dump badging` or equivalent)
- [ ] 4.2 Cold start in light and in dark: frames from a screen recording showing the splash and the hand-over to the calculator; defects fixed or listed (MIUI behaviour reported as seen)
- [ ] 4.3 Report that the themed (monochrome) icon is verified by the render test only, because the device runs Android 12
- [ ] 4.4 Full clean build with credentials at build time, all existing tests still pass, APK size reported, `openspec validate app-branding --strict`
