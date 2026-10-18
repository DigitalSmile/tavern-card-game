# ADR 0151 — The mulligan reads out its cards

Status: Accepted (2026-10-10). Amends [ADR 0057](0057-m4-slice-1-card-picker.md) (the card picker). The owner asked: "Mulling - let's redo the interface, I cannot see what the card is doing, only name". Amended by [ADR 0153](0153-the-mulligan-panel-keeps-its-size.md).

## Context

The card picker (the mulligan, and any choice of cards off the table) showed each card's face and name. The ability was on the face only as the frame's art draws it, too small to read at the picker's 170 px. Reading a card meant leaving the picker: a right click does nothing there, so the player had to hide the picker and find the card in the hand. On the board the hovered card's ability stands below it (ADR 0124), but the picker covers the board.

## Decision

1. **A pane beside the cards reads out one card** (`PickView.read`, `#pick-read`). It shows the name, the kind line, the categories, the ability with its keywords in gold (the inspect view's `InspectView.ability`, its own id `pick-read-ability`), and what each keyword means. The type is larger than anywhere else in the picker: 20 px for the text and 30 px for the name at 1920 wide, 19 and 26 px at 1600, 17 and 22 px at 1280. The cards stay at the left in rows of five. The card read out is outlined in gold (`.pick-card-read`).
2. **It reads the card under the pointer.** `HoverWatch` (new package `app.widget`) wraps each card and tells the screen its index when the pointer enters it or moves over it. It consumes nothing, so the card's press still swaps it. The screen keeps the index (`MatchScreen.pickReading`) until another card is pointed at, so the pane does not empty while the pointer crosses the gaps between cards. It starts on the first card and goes back to it when the picker closes. A swapped card is read out in its place.
3. **The pane scrolls** when a card says more than the cards' height holds (`.pick-read-scroll`: at most 600, 560 and 440 px at the three widths). Queen Meve's four keywords would otherwise push the panel past a 720-pixel window. Each card gets a scroll view of its own (keyed by its index), so a new card is read from its top.
4. **What the pane says comes with the pick**: `PickCard.details`, the inspect view's `CardDetails` (`Inspector.of` for a card on the table, in a deck or a graveyard; the new `Inspector.printed(instance, def, lexicon)` for a Create effect's offer, which has no place and nothing on it yet). The graveyard browser and the cards played still build `PickCard`s without details.
5. A yes/no question has no cards, so it has no pane.

## Consequences

- Offscreen pictures of a starter mulligan with the real faces and the UI kit at 1920 × 1080, 1600 × 900 and 1280 × 720: the panel fits each window with no overrun, and Queen Meve's ability and keywords are readable beside the cards. At the two smaller sizes the keywords scroll.
- Tests: `PickViewTest.thePaneReadsOutTheCardItIsGivenWithItsAbilityAndKeywords` (the name, the ability's words, the pane at the right of the cards, the card marked, no overrun, clamped past the last card), `thePointerOnACardAsksForItToBeReadOut` (through the router, a card that cannot be picked too), `aYesNoQuestionShowsItsAnswersAndNoCards` (no pane); `HoverWatchTest` (the entry and every move told, nothing consumed); `MatchScreenTest.theMulligansPaneReadsOutTheCardThePointerIsOn` (through the screen: the first card at first, the card under the pointer after several moves, kept off the cards, the replacement after a swap; it fails without the wiring); `PicksTest` (the mulligan's details, an offer's printed details).
