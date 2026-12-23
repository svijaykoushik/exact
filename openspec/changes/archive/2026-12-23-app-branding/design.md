## Context

Observed in the repository:

- The manifest has no `android:icon` or `android:roundIcon`, and the application theme is the framework's `Theme.Material.Light.NoActionBar`. A cold start therefore shows the platform default icon, and a blank light window before the first Compose frame. In dark mode that window is white, then the dark calculator appears: a flash that exists today.
- `minSdk` is 26, so adaptive icons need no raster fallback and no `-v26` resource qualifiers. The test device (M2010J19SI) runs Android 12: the system splash is available, themed (monochrome) icons are not (Android 13).
- `MainActivity` is a `ComponentActivity` with `enableEdgeToEdge()`; the Even Design System supplies `EvenTheme` and its surface colors in Compose only.
- `androidx.core:core-splashscreen` is not in the local Gradle cache. Google's Maven lists 1.2.0 as the release (checked while planning); the version is verified again at apply by resolution.
- The reference image is a photograph of the Even app icon on a phone screen (240 x 240 JPEG): a cream rounded tile with a terracotta half disc above a dark half disc, separated by a thin gap.

Decisions about *what the artwork looks like* were made with the user: the palette comes from the reference image; the icon is a calculator silhouette. A rendering of the proposed artwork is in `icon-preview.png` next to this file (circle and rounded-square masks, light and dark splash).

## Decisions

1. **Palette: three colours sampled from the reference.** Averaged over 6 x 6 pixel patches of the 240 px image: cream `#E5DECE`, terracotta `#BC5E45`, dark brown `#3B3128`. They are approximate (a photograph of a screen) and are the brand palette of this change, kept in `res/values/colors_brand.xml` with the source in a comment. The Even Design System colours are not read at run time by the icon (a launcher icon is a resource, outside Compose). At apply the three values are compared with the design system's Terracotta, Ink and Surface tokens and the differences are written to `docs/design-system-gaps.md`; the palette is not silently replaced by the design system's values.
2. **Geometry on the 108 x 108 dp canvas** (all inside the 66 dp safe circle, centre 54,54): body, a rounded rectangle 34,28 to 74,84 with corner radius 8, dark brown; display, a half disc of radius 15 centred at 54,49 with its flat side down, terracotta (an echo of the half disc of the Even mark); keys, a 3 x 3 grid of 7 x 7 rounded squares (radius 1.8) at x = 40.5, 50.5, 60.5 and y = 54, 64, 74, cream, with the key at the bottom right in terracotta (the equals key). Background layer: solid cream.
3. **Layers.** `mipmap-anydpi/ic_launcher.xml` and `ic_launcher_round.xml` (same content) with `background` (colour), `foreground` (vector) and `monochrome` (vector). The monochrome vector is the body as one even-odd path with the display and the eight keys as holes, filled with an opaque colour that the launcher tints. No raster images.
4. **Splash.** A starting theme `Theme.Calculator.Starting` with parent `Theme.SplashScreen` from the library: `windowSplashScreenBackground` is cream (light) and dark brown (`values-night`), `windowSplashScreenAnimatedIcon` is a vector of the silhouette without background (the light variant the same as the foreground layer, the night variant with the body in cream and the keys in dark brown), `postSplashScreenTheme` is the app theme. `installSplashScreen()` is called before `super.onCreate`; no keep-on-screen condition and no custom exit animation, so the splash ends with the first frame. The library gives Android 8 to 11 the same look; Android 12 and later use the system splash with the same attributes.
5. **Hand-over theme.** The app theme gets a night counterpart (`values-night`, parent `Theme.Material.NoActionBar`) and a `windowBackground` equal to the design system's surface in light and dark, so no white frame appears in dark mode between splash and first frame. Because the window background must be a resource, the two values are copied from the design system tokens and a JVM test compares them with `LightEvenColors.surface` and `DarkEvenColors.surface`, so they cannot drift.
6. **Verification.**
   - JVM tests over the resource files: every colour in the brand drawables is one of the palette colours; the contrast of body against background is at least 3:1 in the icon, the light splash and the dark splash (the existing `contrastRatio`); icon and round icon declare the three layers; the manifest references them; the `windowBackground` values equal the design system tokens.
   - An instrumented test renders the foreground and the monochrome layers to bitmaps and checks that every visible pixel lies inside the 66 dp safe circle and that the monochrome layer has transparent holes where the display and keys are.
   - On the device: a screenshot of the home screen with the icon at launcher size, and frames extracted from a screen recording of a cold start (light and dark) showing the splash and the hand-over. The monochrome layer cannot be shown on this Android 12 device; it is verified by the render test and reported as such.
7. **Provenance.** The artwork is drawn for this project. Only the palette comes from the reference image; the Even mark's composition (cream tile, two half discs) is echoed by the display half disc, not copied, and no Microsoft icon or logo is used. `docs/third-party-icons.md` records this.

## Risks / Trade-offs

- **OEM splash behaviour.** Some launchers (MIUI) draw their own starting window or ignore the splash icon. Mitigation: verify on the device and report what is seen; the design does not depend on a particular OEM.
- **Sampled colours are approximate.** Mitigation: they are recorded as values with a source, so replacing them with exact brand values later is one file.
- **Splash icon cropping.** The system masks the splash icon to a circle (192 dp visible of 288 dp); the silhouette has an 18 dp margin on the 108 dp canvas, so it is not cut. Verified on the frames.
- **Dark splash uses the palette's dark brown, not a darker shade.** This keeps the palette to three colours; the cost is a splash that is lighter than a pure dark surface. Accepted.

## Open Questions

- Whether the Play listing icon (512 px) and feature graphics are wanted; out of scope here and a later change if needed.
- Whether the user wants the artwork adjusted after seeing it on the device (the plan allows the geometry to change without changing the requirements).
