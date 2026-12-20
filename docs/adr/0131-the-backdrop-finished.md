# ADR 0131 — The menu backdrop finished: hearths apart from candles, the sun at rest, a still under reduced motion

Status: Accepted (2026-10-09). Amends [ADR 0129](0129-the-menu-backdrops-prepared.md) and [ADR 0130](0130-the-animated-menu-backdrop.md). The owner asked: "fix what's left in animating background".

## Context

ADR 0130 left two things open: reduced motion, and the backdrop plan's separate lights (the hearth apart from the candles, the moonlit windows). Looking at the masks again found a third: the war camp's setting sun is as bright and warm as a flame, so ADR 0129's colour test took it for one. It swayed, flickered, glowed and shed embers into the sky.

## Decision

1. **Blue is the big fires' share of the light** (`tools.menu.BackdropMask`). The flames that make one patch of at least 0.1% of the picture (pixels at least a quarter flame, touching side by side) are a hearth, a campfire or a brazier. Their light, blurred as the green is, over all the light, is the blue. Measured on the four rooms at a quarter size: candle, lantern and chandelier flames cover 20–155 mask pixels, the hearths and the campfire 300–711 (0.1% is 265). The shader (`menu_backdrop.frag`) blends two rhythms by it. Candles: 7.3 and 13.1 rad/s sines and noise at 2.1/s, about ±7%. Big fires: 3.9 and 9.4 rad/s and a deeper noise at 1.3/s, about ±10%.
2. **Still areas** (`tools.menu.StillAreas`): boxes per backdrop key where nothing is flame, whatever its colours. One so far, the war camp's sun (u 0.69–0.77, v 0.32–0.43). The masks were made again with `tavern-tools menu`.
3. **A still under reduced motion.** When the desktop asks for less movement (`Host.reducedMotion()`, read in `TavernApp` after `start`), `MenuBackdrop` is built still. It shows the first room at 6 s into its hold, at once (no fade from black), and never moves on to the next room. The shader skips embers and motes (`options.w`), and since the time stands still, nothing else moves either. The canvas stays continuous: a canvas that is not continuous draws once, before the picture has decoded, and would stay dark.
4. **Not done: the moonlit windows.** The README puts the window glass in the mask's alpha, but Goldberry's decoder premultiplies, so an alpha below 1 would darken the other three channels. The moonlight's ±4% over 30 s would hardly show anyway.

## Consequences

- The masks' blue, seen as a picture: the tavern's hearth, the camp's fire and the salon's hearth are big fires. The tavern's candles, the war camp's lantern and the salon's candelabrum and chandelier are candles. The sun is gone from the war camp's mask.
- Tests: `BackdropMaskTest` (the blue is the hearth's share, not the candle's; a big fire is a patch covering 0.1%), `StillAreasTest` (the war camp's sun; a flame in a still area leaves the mask empty), `MenuBackdropGpuTest` (a big fire's light keeps another rhythm than a candle's; a still shows the first room at once and holds it, its flame at rest).
