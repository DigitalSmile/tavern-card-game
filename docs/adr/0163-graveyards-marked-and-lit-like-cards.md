# ADR 0163 — Graveyards marked and lit like cards

Status: Accepted (2026-10-10). Amends [ADR 0058](0058-m4-slice-2-graveyard-browser-and-history.md) and [ADR 0135](0135-the-cursors-over-the-board.md). The owner asked: "Make graveyard selectable like anything else".

## Context

A click on a graveyard opens its browser (ADR 0058). Nothing said so. A card a click acts on wears the green mark rim (ADR 0081), lights and lifts under the pointer, and the cursor changes over it (ADR 0135). A graveyard did none of that. It was a pile like the decks, which no click opens.

## Decision

1. **Marked**: `BoardScene.markedPiles` holds the piles a click acts on, and their top layers wear the mark rim, the instances' `mark` as a card's. The screen marks the graveyards with cards in them (`MatchScreen.graveyards`) whenever it settles, in either side's turn, since browsing is always allowed. It clears them while the board plays out a change and while a card is dragged, as it clears the cards' marks. Empty graveyards and the decks are never marked.
2. **Lit under the pointer**: `BoardScene.hoverPile` takes the graveyard under the pointer when no card is (`MatchScreen.moved`). Its top layer is lit with the hover glow and lifted by a row card's hover lift. Leaving the board, or moving off it, takes the hover away (`left`).
3. **The cursor** is the pointer over a graveyard, as over the coin (`BoardCursor`: a press acts here).

## Consequences

- Tests:
  - `BoardSceneTest.aMarkedGraveyardsTopLayerWearsTheRimAndUnderThePointerIsLitAndLifted`: the top layer alone marked, lit and lifted; the deck not marked.
  - `BoardRendererGpuTest.aMarkedGraveyardWearsTheGreenRimOnItsTopLayer`: on the GPU, the top layer's edge green when marked.
  - `MatchScreenTest.aGraveyardWithCardsIsMarkedAndLightsUnderThePointer`: through the screen, a round played out to fill the graveyards and the second round's mulligan done; the player's graveyard marked, lit under the pointer with the pointer cursor, and dark again off it. Empty graveyards are unmarked at the start.
