# Proposal

## Why

The app has no launcher icon and no splash screen of its own. The manifest declares neither, so the launcher shows the platform's default icon, and a cold start shows a blank window in the framework theme before the first frame. The app is otherwise complete for Standard and Scientific, and the icon and splash are the first things a user sees. The Even brand has a recognisable look (a cream tile, a terracotta half disc over a dark half disc), given by the reference image the user supplied, and the app should carry it.

## What Changes

- **Adaptive launcher icon** (`app-branding`): a calculator silhouette (dark brown body, terracotta half-disc display, cream keys, one terracotta key) as the foreground layer of an adaptive icon on a cream background layer, plus a monochrome layer for themed icons (Android 13 and later), declared for both `icon` and `roundIcon`.
- **Splash screen**: the Android 12 system splash with the same silhouette on the cream background in the light theme and a dark background with a light silhouette in the dark theme; `androidx.core:core-splashscreen` 1.2.0 so that Android 8 to 11 (minSdk 26) get the same splash. The splash hands over to the existing app theme and is never held artificially.
- **Brand palette**: the three colours sampled from the user's reference image, kept in one resource file with a recorded source, and a test that every brand drawable uses only those colours.
- **Verification**: resource and geometry tests (safe zone, monochrome, palette, contrast), a device check of the launcher icon and of the cold-start splash (frames of a screen recording), and the licence note for the artwork.

Out of scope: the Google Play store listing icon and graphics, a branded animated splash, an in-app logo or about screen, a notification or widget icon, raster (PNG) fallbacks (minSdk 26 supports adaptive icons), and any change to the calculator, the Even Design System or the engine.

## Capabilities

### New Capabilities
- `app-branding`: the launcher icon (adaptive, round and monochrome), the splash screen in light and dark, the brand palette and the rules the artwork has to meet.

### Modified Capabilities

## Impact

- `app`: new resources (`mipmap-anydpi`, vector drawables, `colors_brand.xml` with a night variant, a splash theme), manifest `icon`, `roundIcon` and `theme`, a one-line `installSplashScreen()` call in `MainActivity`, the dependency `androidx.core:core-splashscreen:1.2.0` (version verified on Google's Maven; added to the version catalog).
- Tests: JVM tests of the resources; an instrumented test that renders the foreground and checks its safe zone.
- Docs: `docs/third-party-icons.md` gains the artwork provenance (original work, palette only taken from the reference); `NOTICE` unchanged (no third-party code).
- No change to `calc-core` or to the existing main specs.
