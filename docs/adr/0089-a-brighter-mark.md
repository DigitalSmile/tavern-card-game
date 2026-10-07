# ADR 0089 — A brighter mark

Status: Accepted (2026-10-07). The owner's request: "Make glow a bit more bright". Follows ADR 0080–0082.

## Context

The mark (the green band on the cards the player can act on now) is `MARK_GREEN` (0.42, 1.0, 0.5) × `GLOW_MARK` in HDR. ADR 0080 set `GLOW_MARK` to 1.6, so its brightest channel is 0.6 past the bloom's threshold of 1. ADR 0081 and 0082 thinned the band to 0.012 card heights with a 0.007 fade. At that brightness the bloom barely reaches past the card's edge, and the owner wants a little more glow.

## Decision

`GLOW_MARK` 1.6 → 2.2. The brightest channel is now 1.2 past the threshold, twice ADR 0080's, and still well short of the 2.0 (`GLOW_MARK` 3.0) that bloomed into a wide halo before ADR 0079. The band's width and colour stay.

## Consequences

- `BoardRendererGpuTest.aMarkedCardsRimIsAThinGreenBandWithANarrowGlow` now asks the glow beside the card to show (at least 4 levels of green over the unbloomed picture) and to stay narrow (at most 12, was at most 6). It measures 7. The old shader fails the new lower bound.
- Shaders recompiled (`:render:compileShaders`).
