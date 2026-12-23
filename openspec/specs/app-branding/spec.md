# app-branding Specification

## Purpose

The identity the app shows outside the calculator itself: its launcher icon and its splash screen, built from one palette and one silhouette, so that the app is recognisable on the home screen and at launch.

## Requirements

### Requirement: Adaptive launcher icon
The app SHALL declare an adaptive launcher icon, for both the icon and the round icon, with a background layer, a foreground layer showing a calculator silhouette, and a monochrome layer of the same silhouette. The foreground SHALL keep every visible pixel inside the central safe zone (66 dp of the 108 dp canvas) so that no launcher mask crops it.

#### Scenario: Masks
- **WHEN** the icon is shown under a circular, a rounded-square or a squircle mask
- **THEN** the whole silhouette is visible and none of it is cut by the mask

#### Scenario: Themed icon
- **WHEN** the launcher shows themed icons on Android 13 or later
- **THEN** the monochrome layer is used, as a single-colour silhouette with the display and keys as openings

### Requirement: Silhouette
The silhouette SHALL read as a calculator at launcher size: a body, a display shaped as a half disc, and a grid of keys, with one key in the accent colour. It SHALL be original artwork and SHALL NOT reproduce the Even or Microsoft logos or any Microsoft icon.

#### Scenario: Recognisable at small size
- **WHEN** the icon is rendered at 48 dp
- **THEN** the body, the display and the key grid are distinguishable

### Requirement: Brand palette
The icon and splash SHALL use only the brand palette, sampled from the reference image supplied for the project: a cream, a terracotta and a dark brown, with the source and the values recorded. The silhouette SHALL keep a contrast ratio of at least 3 to 1 against the layer it sits on, in the icon and in the splash in light and dark.

#### Scenario: Only palette colours
- **WHEN** the brand drawables and colour resources are inspected
- **THEN** every colour is one of the recorded palette colours

#### Scenario: Contrast
- **WHEN** the silhouette body is compared with its background in the icon and in each splash variant
- **THEN** the ratio is at least 3 to 1

### Requirement: Splash screen
The app SHALL show a splash screen at a cold start on every supported Android version (8.0 and later): the silhouette centred on a background of the brand cream in the light theme and a dark background with a light silhouette in the dark theme. The splash SHALL end when the first frame of the app is ready and SHALL NOT be held for a fixed time.

#### Scenario: Cold start
- **WHEN** the app is started from the launcher while it is not running
- **THEN** the splash with the silhouette is shown, then the calculator appears without a blank window in between

#### Scenario: Dark theme
- **WHEN** the system is in dark mode and the app is started
- **THEN** the splash has the dark background and the light silhouette

### Requirement: Hand-over to the app theme
After the splash the app SHALL use its normal theme, with no flash of a different background colour, in light and in dark.

#### Scenario: No flash
- **WHEN** the splash ends
- **THEN** the first calculator frame has the same background colour family as the splash and no white or black frame appears between them
