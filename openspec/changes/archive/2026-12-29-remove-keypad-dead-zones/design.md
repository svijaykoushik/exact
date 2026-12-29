# Design

## Context

See proposal.md for motivation. `CalcKey` is a clickable Material3 `Surface`, whose touch area is clipped to its
16 dp rounded shape. The 8 dp gaps come from `spacedBy` and row padding, which belong to no key. `ActionChip`
already separates a larger touch box from a smaller drawn surface.

The cause is read from the code and from knowledge of Compose hit testing; it is not yet reproduced. The first
task is a failing test.

## Goals / Non-Goals

**Goals:** no dead area inside a grid; the same pixels as before.

**Non-Goals:** what the proposal lists as out of scope; the screen margin outside a grid.

## Decisions

**The key owns its cell.** `CalcKey` becomes a clickable rectangular box around a non-clickable `Surface` inset by
a key inset. The box carries the click, semantics and test tag; the surface draws the shape and the ripple, sharing
the box's interaction source so pressed and focused states stay on the rounded shape.

**The inset is provided by the row.** A composition local, zero by default and set by `KeyRow`, so keys outside
grids do not change. A grid row drops its `spacedBy` and vertical padding and lays itself out half a gap wider than
its container on each side, so the drawn keys stay where they are and no container changes its padding. The minimum
and fixed key heights apply to the drawn surface; the cell adds the inset. The converter uses the same row; its
bottom row works its key widths out from the row width, to keep them as they were. The flyout rows are drawn 12 dp
apart, so they take a 6 dp vertical inset.

Alternatives: a rectangular touch area of the same size only recovers the corners (4-6% of a cell); a single
pointer handler on the grid that picks the nearest key would have to reimplement press states and accessibility;
upstream's smaller gaps and corners change the design and still leave dead area.

**Drift: measure before changing.** The keypads sit in a `verticalScroll`. Whether it takes a small drag when the
content fits is not verified. If the drifting-tap test fails, enable the scroll only when the content overflows.

## Risks / Trade-offs

- [Gap taps beside `C`/`CE` now clear] -> accepted; the nearer key is the expected one.
- [Accessibility bounds grow by the inset, so existing 48 dp assertions pass more easily] -> a test also checks the
  drawn size.
- [Ripple origin shifts by the inset] -> 4 dp, not visible in practice.
- [Synthetic taps are exact, fingers are not] -> an on-device typing check by the user closes the change.
