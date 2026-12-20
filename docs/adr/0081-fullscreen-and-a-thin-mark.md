# ADR 0081 — The game opens fullscreen; the mark's band a third as thick

Status: Accepted (2026-10-07). The owner's requests after ADR 0080.

## Context

- The game opened a 1600 × 900 window (`TavernApp.size()`), whatever the display.
- ADR 0080 drew the mark as a band 0.055 card heights deep, fading inwards over another 0.03, glowing softly. The owner found the glowing edge far too wide and asked for it at least three times thinner.

Goldberry offers two ways to fill the screen:

- `Application.maximized()`: a window filling the desktop's work area;
- `Host.setFullscreen(boolean)`: the display, if the platform allows it (`canFullscreen()`), with `onFullscreenChanged` reporting the result.

## Decision

### Fullscreen

- **`TavernApp.start(host)`** asks for fullscreen when the platform can do it, and logs each change ("fullscreen (F11 for a window)").
- **F11** goes in and out of fullscreen (`host.shortcut`).
- **`maximized()`** is true, so leaving fullscreen leaves a maximized window, not a small one. Where the platform cannot go fullscreen, the window opens maximized.
- **`--windowed`** (`GameOptions.windowed`) opens the 1600 × 900 window as before. So does any of Goldberry's launcher options that ask for a known size (`--frames=`, `--capture=`, `--size=`), so captures and measurements keep their size.

Checked on GNOME Wayland: a plain run logs "fullscreen", and a `--frames --capture` run writes a 1600 × 900 picture.

### The mark

`MARK_BAND` 0.055 → 0.018 and `MARK_SOFT` 0.03 → 0.01, a third of each. The colour and `GLOW_MARK` = 1.6 stay. With so little bright area, the bloom's spill shrinks with it. At 1080p the green outline is a few pixels wide, and its glow reaches only a few pixels past the edge: the board's green channel reads 46 just outside, against 31 a few pixels further out.

The GPU test is now `aMarkedCardsRimIsAThinGreenBandWithANarrowGlow`:

- a pixel 0.008 card heights inside the edge is green;
- one 0.06 inside is the face's own colour;
- 0.04 world units outside the card, bloom adds at most 6 levels of green.

## Consequences

- Captures (ADR 0047) are unchanged: launcher sizing options imply `--windowed`.
- Tests: `GameOptionsTest.theGameIsFullscreenUnlessWindowedOrCaptured`; the mark's GPU test above.
