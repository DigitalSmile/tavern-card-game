# ADR 0164 — Goldberry build 10: the owner's cursors, a closed hand mid-drag, the kit's plates over the board

Status: Accepted (2026-10-10). Updates the pin of [ADR 0108](0108-goldberry-build-9.md). Its pin updated by [ADR 0205](0205-goldberry-build-14.md).

## Context

Goldberry published build 10 of `2026.2-SNAPSHOT` (`2026.2-20261010.132757-10`). It answers two of the three open issues of [goldberry-issues.md](../goldberry-issues.md):

| Issue | Fix |
|---|---|
| GB-032 | `Frame.drawNineSlice(image, NinePatch, x, y, width, height[, alpha])`: a painter draws a picture cut in nine by the stylesheet's own rules (`dev.goldberry.paint.slice.NinePatch`: slice lines, side widths, fill, repeat, density) |
| GB-033 | `Application.cursors()` gives a CSS shape the application's pictures (`dev.goldberry.input.cursor.CursorImage`, one per size with its hot spot); while the pointer is captured, a change to the capturing box's own `cursor` changes the shape |

GB-034 (`text-align: left`/`right`) was filed after the build and is still open; the game needs nothing from it now. The build also refuses a KDL property nothing reads (Goldberry ADR-0587); the game has no KDL documents.

Two places waited on these (house rule: no workarounds): the owner's cursors were read and checked but not shown, and a drag kept the open hand (ADR 0135); the three plates painted over the board kept their rounded rectangles while every widget wore the UI kit (ADR 0127).

## Decision

1. **Pin build 10** (`gradle.properties`). The build broke in one place: `TavernApp` had a private `cursors()` that read the set and logged "waiting on GB-033", which clashed with the new `Application.cursors()`.
2. **GB-033: the owner's cursors.**
   - `CursorSet.images()` decodes every shape of `assets-local/cursors` at every size (32, 48, 64, 96) into a `CursorImage` with that size's hotspot, smallest first.
   - `TavernApp.cursors()` overrides `Application.cursors()` and returns them. Goldberry reads them once, before `start`, and shows the size the display's scale wants. With no set, or one that cannot be read, it returns none and logs why, and the platform's shapes stay.
   - The shapes stay CSS's. `match.css`'s board cursors (ADR 0135), the toolkit's `pointer` on buttons and `text` in fields now all show the owner's pictures; a shape the set does not draw is the platform's.
   - A drag closes the hand. The stage's class turns to `cursor-grabbing` as soon as a card is lifted, so the box holding the pointer has a new `cursor`, and Goldberry follows it. Nothing in the game changed for this.
3. **GB-032: the kit's plates over the board.**
   - `app.theme.kit.KitPlate`: a kit sprite cut in nine for a painter. Its sides are drawn as `kit-border(KEY F)` draws them (each inset at layout size, times a factor). Its picture is asked of the toolkit's picture cache under the address the stylesheet writes, so the stylesheet, the loading screen (ADR 0134) and the painters share one decode. `draw` says when the picture has not come yet, and the painter draws its colour plate for that frame.
   - `app.match.screen.BoardPlates` names the sprites:
     - the hovered card's name: `name-plate`, the band with pointed gilt ends that already carries the Character's name in the HUD (ADR 0160). It is drawn as tall as the plate at the sprite's own proportions, and the name's padding leaves room for the ends;
     - its ability: `panel-plain-small`, the panel the inspect view's card text sits in. `tooltip` was the issue's guess, but its tip points left, which is wrong for a box under or beside the card;
     - the coin's caption: `plaque-small`, drawn at 88% at rest and whole under the pointer, with the ink brightening as before (ADR 0125).
     A box's frame is drawn 0.8 times the padding round its text, so the text never touches the gilt.
   - `CardTags` and `CoinCaption` take the plates. `MatchScreen` has a `plates` component, and `TavernApp` makes one set from `TavernStyle.kit()` for every match. Without the art set they are `BoardPlates.NONE`, and the plates are drawn from colours as before, just as the stylesheet keeps `tavern.css` without the kit.

## Consequences

- The only open Goldberry issue is GB-034, which the game does not need.
- ADR 0138's playback model A will need a loop range from Goldberry. It had been noted as "GB-034"; that number now belongs to `text-align`, so the request is filed under a new number when the owner chooses A.
- Tests:
  - `CursorSetTest`: every size of a shape handed over with its own hotspot, smallest first; a hotspot outside its picture refused; the repository's nine shapes decode into 36 pictures.
  - `MatchScreenTest.aDraggedCardClosesTheHandOnceItIsLifted`: through the router, `grab` over a playable hand card, `grabbing` once it is dragged.
  - `KitPlateTest`: sides as the stylesheet draws them, at 1× and 2×; a sprite drawn whole is no plate; nothing drawn while the picture is on its way; then a plate covers its rectangle and nothing outside it.
  - `BoardPlatesTest`: each plate wears its sprite; no kit gives `NONE`, and a kit without a sprite is refused; the name plate fitted to its height; a frame inside its padding; the name's padding clears the pointed ends; the art set's kit has all three.
- Looked at on an offscreen picture at 15 px and 24 px type: the name plate keeps its pointed ends, the ability box has the inspect view's frame, and the caption is on the riveted plaque.
