# ADR 0135 — The cursors: the board's shapes by what a press does; the owner's pictures wait on GB-033

Status: Accepted (2026-10-09). The owner asked: "use cursors in assets for the game". The pictures are the owner's: `assets-local/cursors` (nine shapes provided in a local pack, each at 32, 48, 64 and 96 px, with `cursors.json` giving every size's hotspot and the CSS keyword each stands for).

## Context

Goldberry build 9 shows only the platform's cursors. `render.Cursor` is an enum of CSS shapes, and the SDL window maps each to a system cursor (`grab` and `grabbing` to `move`). No stylesheet rule, window call or application hook takes a picture. Drawing the pictures on a canvas under the pointer, with the system cursor hidden, would be a second cursor kept by the game, which is the kind of workaround the house rule forbids. So the pictures wait on Goldberry, filed as **GB-033**. What the game can already do is pick the right shape, and that is the part of the request built here.

## Decision

1. **`app.cursor.CursorSet`** reads `cursors.json` (schema 1) from `-Dtavern.cursors`, `TAVERN_CURSORS`, `./assets-local/cursors` or `../assets-local/cursors`. Each `GameCursor` has its Goldberry shape (the CSS keyword), its picture and hotspot at each size, and `size(pixels)` for a display scale. A shape missing a picture is left out. `TavernApp.start` reads the set and logs it ("cursor pictures: 9 shapes …, waiting on GB-033"). Once Goldberry takes pictures, this set is what the game hands it.
2. **`BoardCursor`** chooses the shape over the board from what a press would do there:
   - `grabbing` while a card is held;
   - `progress` while the board plays out a change;
   - `grab` on a hand card that can be played;
   - `crosshair` on a card on the table that a click chooses;
   - `pointer` on the coin and on a row that answers the question asked;
   - else the arrow.

   The match's stage wears its class (`cursor-grab` …). `match.css` gives the stage's own full-size canvases that `cursor`, because Goldberry reads the cursor off the box under the pointer. The portraits inside the panels are not the stage's children and keep their own. Buttons, fields and pressables keep the toolkit's `pointer`, `text` and `not-allowed`.
3. **A drag keeps `grab`.** Goldberry freezes the cursor while the pointer is captured (`PointerRouter.updateCursor`), so a dragged card shows the shape the drag began with. A card picked up by a click (ADR 0122) shows `grabbing`. GB-033 asks for both: pictures, and a drag's shape that follows its box.

## Consequences

- With system cursors today: an open hand where a card can be picked up (on X11 and Windows, `move` stands in for it), the crosshair on targets, a busy arrow while the board plays out. The owner's pictures take over when GB-033 is fixed, without changes to the board.
- `CursorSetTest` checks a local cursor pack when one is available.
- Tests:
  - `BoardCursorTest`: each place has its shape; a held card first, then the board at work.
  - `CursorSetTest`: shapes read with their sizes and hotspots; a shape missing a picture is left out; another schema is refused; the repository's nine at every size, hotspots inside, every shape the board uses drawn.
  - `MatchScreenTest.thePointerGrabsAPlayableHandCardAndHoldsAPickedUpOne`: through the router, `grab` over a playable hand card, `grabbing` once it is picked up.
