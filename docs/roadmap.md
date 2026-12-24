# Roadmap

A hand-kept backlog. It is **not** an OpenSpec artifact: nothing validates it, and it is not updated by archiving.
What the app does today is in `openspec/specs/`; what was built and why is in `openspec/changes/archive/`.
An item here becomes real when it is proposed as an OpenSpec change.

## Done (archived)

`bootstrap-project`, `test-oracle-and-vectors`, `ratpack-numbers`, `ratpack-functions`, `engine-core`,
`history-memory`, `formatting-localization`, `android-shell-and-design-system`, `app-branding`, `ui-programmer`,
`units-converter` (implemented; archiving and its on-device check are still open, see below).

## Planned changes (not yet proposed)

| Change | Scope |
|---|---|
| `units-whimsical-and-suggestions` | The converter's whimsical units (upstream's banana, elephant and the like) and its suggested values, left out of `units-converter` |
| `date-calculations` | Date difference and add/subtract (`calc-dates`) and screen |
| `currency-conversion` | Currency conversion, handled separately because it needs rates from a network source |

## Deferred checks

`units-converter`: the Compose tests ran on a Xiaomi M2010J19SI (Android 12) and pass (41 of 41). Still not done: TalkBack on the
fields, and a look at the converter in the light theme and in landscape.

## Deferred checks from archived changes

`app-branding` was archived with these tasks open:

- Run `BrandingRenderTest` (safe zone and monochrome openings) on a device.
- Look at the launcher icon at launcher size on the home screen.
- Record a cold start in light and dark and check the splash and its hand-over (MIUI may draw its own starting window).
- The themed (monochrome) icon needs Android 13 or later; the test phone runs Android 12, so only the render test covers it.
- A final clean build with credentials and APK size.

Other known limitations: landscape on a phone scrolls the scientific keypad; the elastic overscroll at the last function
group uses the platform default and was not visually verified; the Tabler copyright line in `docs/third-party-icons.md`
must be checked before release.
