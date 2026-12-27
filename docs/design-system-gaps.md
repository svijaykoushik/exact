# Even Design System: gaps met by the app

The app uses the Even Design System 1.0.0 colors, typography and theme only. What it needed and the system
does not provide is listed here, with what the app does instead. Nothing was changed in the design system.

| Gap | What the app does |
|---|---|
| No spacing scale | `CalcDimens` in `app/.../design/CalcTokens.kt` (key gap 8dp, screen padding 16dp) |
| No shape tokens | Key corner 16dp in `CalcDimens` |
| No size tokens for touch targets | Minimum key size 48dp, height 52dp in `CalcDimens`; a test asserts at least 48dp |
| No compact chip height token for action bars | `ActionChipHeight` (36 dp) and `ActionChipCorner` (12 dp) in `CalcDimens` for the Standard action bar, wrapped in a 48 dp minimum touch target |
| No key or button state tokens (pressed, selected, disabled) | `keyColors()` in `CalcTokens.kt` maps each key role to design-system colors; a pending operator uses `primaryContainer` with a `primary` border; disabled keys use alpha 0.38 |
| No semantic roles for operator, equals, clear, memory | The role mapping in `keyColors()`: operators `primary` / `onPrimary`; equals `secondary` with the better-contrast of `onSecondary` or `ink`; clear `terracottaSoft`; memory `amberSoft`; digits `surfaceElevated`; functions `card` with an `outline` border |
| `onSecondary` on `secondary` (amber) is 3.14:1 in the light theme, below the 4.5:1 of WCAG AA | The equals key uses `ink` there (4.88:1); `DesignTokensTest` asserts both the failure and the choice |
| No elevation tokens | Keys are flat; panels use the `ModalBottomSheet` defaults |
| No size token for a dense toggle (the programmer bit panel) | Bit toggles are 40 dp wide and 48 dp tall (`CalcDimens.BitWidth`, `BitHeight`) so that eight fit a 360 dp phone; the 48 dp minimum width of other keys is not met, which is a deliberate deviation. The design system owner may prefer 48 dp and a scrolling panel. `DesignTokensTest` asserts the height and the set/unset contrast |
| No component for a dropdown picker (converter category and units) | Material3 `DropdownMenu` with the theme's colors; the trigger is a `TextButton` |
| No swap icon (the converter's swap key) | The key carries the text `⇅` with a spoken description; no new icon was added to the app's Tabler set |
| No component for segmented controls or panels | Material3 `SegmentedButton`, `ModalBottomSheet` and `TabRow` with the theme's colors |

The contrast of every key role in light and dark, and of the display, is checked by `DesignTokensTest`.

## Brand palette versus the design system (app-branding)

The launcher icon and splash use a three-colour brand palette sampled from the reference image of the Even app icon
(`app/src/main/res/values/colors_brand.xml`). It is not the same as the design system's tokens, and the icon is a resource
outside Compose, so the app does not read the tokens for it. Nothing was replaced silently:

| Role | Brand palette (sampled, approximate) | Design system 1.0.0 (light / dark) |
|---|---|---|
| Cream | `#E5DECE` | `surface` / `background` `#FAF7F2` / `#1A1816` (lighter, warmer-white) |
| Terracotta | `#BC5E45` | `terracotta` `#C45B47` / `#E58673` (close in light) |
| Dark brown | `#3B3128` | `ink` `#231F1C` / `#F3EDE5` (darker in light) |

The window background shown before the first Compose frame (`window_background`) copies the design system `background`
in light and dark; `BrandResourcesTest` fails if they drift. For the design system owner: publish the exact brand values
(or confirm the design system's values should replace the sampled ones), and consider exposing brand and launcher colours.
