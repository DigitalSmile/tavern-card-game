# ADR 0080 — The mark glows again, softer, on a thicker band

Status: Accepted (2026-10-07). Supersedes point 1 of ADR 0079.

## Context

ADR 0079 replaced the mark's glow with a solid green band under the bloom's knee. After seeing it, the owner asked for the glow back, "just not that intense", and for the glowing edge to be thicker.

Before ADR 0079 the band faded out from the very edge over 0.05 card heights, towards a near-white green at `GLOW_MARK` = 3.0, two units past the bloom's threshold of 1. It bloomed into a wide halo around a thin line.

## Decision

`card.frag` draws the mark as follows:

- **A thicker band:** solid for `MARK_BAND` = 0.055 card heights, fading inwards over `MARK_SOFT` = 0.03. ADR 0079's band was 0.04 and 0.015; before that, 0.05 with no solid part.
- **A softer glow:** the colour is `MARK_GREEN` (0.42, 1.0, 0.5) × `GLOW_MARK` = 1.6. Its brightest channel goes past the bloom's threshold by 0.6 instead of 2.0, so the bloom draws a soft light around the edge rather than a halo.
- **The breath** is ±18%, between ADR 0079's ±10% and the original ±35%.

The GPU test `aMarkedCardsRimIsAThickGreenBandThatGlowsSoftly` checks three points:

1. 0.035 card heights inside the edge, still in the band, the pixel is green;
2. the face further in is not;
3. the board just outside is greener with bloom than without, by more than 3 and less than 40 levels. It measures 25 on the reference GPU.

## Consequences

Marked cards read as outlined again from across the table, without the old wash of light over the row.
