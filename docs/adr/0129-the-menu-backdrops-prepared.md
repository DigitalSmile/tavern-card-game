# ADR 0129 — The menu backdrops prepared, with masks of what moves

Status: Accepted (2026-10-09). The owner asked: "use menu images as background, rotate them with animation" and "add animation with GPU to the images, like it is described in readme". This is the first half: the pictures ready for the game. [ADR 0130](0130-the-animated-menu-backdrop.md) draws them. Amended by [ADR 0131](0131-the-backdrop-finished.md).

## Context

Local backdrop images can supply the pictures and light masks for the animation.

## Decision

1. **`tavern-tools menu`** writes the images, masks and `backdrops.json` manifest to a local pack.
2. **The mask is made from the picture's colours, not painted.** At a quarter of the picture's size (688 × 384; the pixels averaged in 4 × 4 squares): **red** how much of a pixel is flame (red from 215 to 245, green from 120 to 180, red over blue from 50 to 110, multiplied: yellow-white cores and orange tongues; not the moonlit windows, not the war camp's red sun), blurred by 1.2 px; **green** the flames blurred wide (σ 4% of the width) and scaled to 1 at the brightest: the firelight. Blue 0 and alpha opaque, unused: one light channel serves candles and hearth alike, and the windows stay still. Checked by eye on all four: the candles and hearth of the tavern, the lantern and the camp's fires, the campfire, the salon's hearth, candelabrum and chandelier.
3. **`render.menu.BackdropManifest`** reads it where the art set is found (`BoardArtManifest.locateRoot`), keeping the backdrops whose picture and mask are both there; `Backdrop` is one of them.

## Consequences

- The output directory holds each prepared image and mask with its `backdrops.json` manifest.
- Tests: `BackdropMaskTest` (a flame is bright and warm, not moonlight or a red sky; its light spreads around it; a picture without fire has an empty mask), `MenuBakeTest` (names and keys from the downloads; JPEG bytes under `.jpg`; masks a quarter of the size; the manifest in order), `BackdropManifestTest` (whole backdrops read in order; none without a manifest or files; another schema refused; the repository's four).
