# Design

## Context

See proposal.md for motivation. `ActionChip` is a clickable 48 dp box around a 36 dp rounded `Surface`; the default
indication is drawn on the box, so it is a rectangle larger than the chip. `CalcKey` already draws its indication
inside its surface from a shared interaction source. `MemoryBar` is its own `Row` with `spacedBy`, so its keys do
not get the key inset that `KeyRow` provides.

## Goals / Non-Goals

**Goals:** feedback within the shape; no dead areas in the memory row; the same pixels at rest.

**Non-Goals:** what the proposal lists as out of scope.

## Decisions

**Chips follow `CalcKey`.** The box keeps the click, role and semantics with no indication; the content of the
surface draws the ripple from the same interaction source. Alternative: clip the box to the chip's shape, which
would also cut the touch area down to the drawn chip.

**The memory row uses `KeyRow`.** It already shares the gaps between its keys and keeps their drawn positions. The
row keeps its horizontal screen padding; its vertical padding comes from the key inset.

## Risks / Trade-offs

- [A screenshot of a press depends on timing] -> compare a long press with the same screen at rest, outside the
  chip's shape.
