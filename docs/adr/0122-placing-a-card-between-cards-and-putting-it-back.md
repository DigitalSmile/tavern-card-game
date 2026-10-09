# ADR 0122 — Placing a card between cards, and putting it back

Status: Accepted (2026-10-09). The owner asked: "make it possible to put a card between cards on deck (with animation). Also you can discard the action with right click or Esc before card is on the table."

## Context

A unit can reach a row two ways ([ADR 0045](0045-m3-slice-3-drag-and-the-hand.md)):
- **By drag.** The card follows the pointer, the row under it opens a gap where it would land (`BoardScene.gap`, the row's cards sliding aside), and letting go plays it into that gap.
- **By click.** A click picks the card up (`MatchController.selected`), and a second click on a row plays it. No gap opened. A click on a card already on the row played the unit into that card's slot, which is not where the player sees the space between two cards.

Esc put back a card picked up by a click, but not a dragged one. A right click always showed the card under the pointer whole (the inspect view, [ADR 0050](0050-card-inspect-view.md)), even with a card in hand.

## Decision

1. **The click path opens the gap too.** While a unit picked up by a click is held and nothing is playing, every pointer move over a row opens the gap where a click would put it (`MatchScreen.heldGap`): the drag's own drop target and `MatchController.dropIndex`, so the same slot and the same animation. Off the rows, for a special or with nothing held, the gap closes.
2. **The click goes where the gap is.** A click with a held unit over a row plays it at the gap's index, whatever card lies under the pointer, so it lands between the cards it was shown between.
3. **A right click or Esc puts the held card back** (`MatchScreen.putBackHeld`), whether picked up by a click or being dragged: the card goes back to the hand, the drag ends and the row closes up. The release of the button that dragged it plays nothing. With nothing held, a right click shows a card whole and Esc goes back or opens the menu, as before.

## Consequences

- `MatchScreenTest.aUnitPickedUpByAClickOpensAGapOverARowAndGoesIntoItBetweenTheCards`: a clicked unit opens a gap over the row and goes into it; the next one, held left of the first card, opens the gap before it and lands there, the first moving aside.
- `MatchScreenTest.aRightClickOrEscPutsBackTheCardHeldBeforeItReachesTheTable`: a right click puts back a clicked card instead of inspecting, and Esc during a drag puts it back without opening the menu; letting go over the row then plays nothing.
- Both run through the offscreen router with moves and drawn frames, as pointer changes must.
