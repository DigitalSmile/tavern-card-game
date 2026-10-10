# ADR 0150 — Row emblems at the left, row scores at the right

Status: Accepted (2026-10-10). Amends [ADR 0121](0121-the-table-after-the-first-games-with-art.md) (row tiles on the rail with emblem and count) and [ADR 0119](0119-expansion-slice-5b-the-table-objects-on-the-signs.md) (the table objects' pictures). The owner asked: "Move row type token to the left side of the board. Leave centered text tokens of row score on the right".

## Context

Since ADR 0121 each row had one tile on the frame's right rail, wearing the row's emblem (a sword for melee, a bow for ranged) in its side's colour, with the row's count written in the tile's lower part so the emblem showed above it. The count was small (0.11 units) and off-centre, and the emblem crowded it.

## Decision

1. **Two tiles a row.** The score tile stays at the right end of each row (`BoardLayout.rowTotal`, the rail's middle). Its count is centred and larger: `ROW_DIGITS` 0.11 → 0.14, and `ROW_COUNT_DOWN` is gone. The emblem goes on a tile of its own at the row's left end (`BoardLayout.rowEmblem`), on the left rail.
2. **The emblem tile stands at x −3.78** (`ROW_EMBLEM_X`, `HALF_WIDTH + 0.03`), nearer the rail's inner edge than the score tile's +3.86. At the mirror of the score tile's place it cleared the leader slots on the table by 0.008 units, but on the screen it overlapped the leader cards' edge: the tile stands on the rail, above the cards, and the camera's perspective pushes it outwards. At −3.78 it clears them by about 0.09 units.
3. **The score tile has a picture without an emblem**: `row-score-blue` and `row-score-red` (`TablePicture.SCORE_NEAR/FAR`, in `assets-local/game/manifest.json`'s `table[]`). The art set has no blank tile, so `scripts/blank-row-tile.py` (Pillow) makes one from each side's melee tile. It finds the sword by its gold, widens the mask to take the sword's shadow, and fills each half of it, row by row, with the stone just beside it mirrored. The centred count covers the softened seam down the middle. Thirteen pictures make the signs' texture array now, not eleven.
4. Without the art set the score tile is the plain tile in its side's colour, as before, and there is no emblem tile: it would have nothing to show.

## Consequences

- An autoplay capture at 1920 × 1080: the sword and bow tiles stand at the rows' left ends, clear of both leaders, and the counts stand alone and centred on the right.
- The goldens `signs-pictures` (the four emblem tiles on the left rail, the counts centred) and `signs` (no pictures: the larger counts) are updated.
- Tests: `SignArrangementTest.aRowsCountIsCentredOnItsScoreTileAndItsEmblemLiesAcrossTheBoard`, `anEmblemTileLiesOnTheLeftRailClearOfTheLeaders`, `withPicturesTheSignsWearTheTableObjects` (eight tiles, the score pictures), `eachRowHasATileAtItsEndAndEachPileADiamondOnTop` (the emblem tiles with pictures only); `BoardLayoutTest.aRowsEmblemLiesOnTheLeftRailAcrossFromItsTotal`, `aHandHasNoTotal`.
