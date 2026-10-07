# ADR 0083 — The hovered hand card keeps the hover while the pointer is on it

Status: Accepted (2026-10-07). A fix to ADR 0079's hand picking, reported by the owner. Not enough on its own in the game: the match screen cleared the hover before picking, see [ADR 0084](0084-hover-survives-the-capture-phase-clear.md).

## Context

ADR 0079 picks the player's hand by its slots at rest. The card whose resting slot is under the pointer is hovered, whatever the zoom and the spread draw. The zoomed card is, as drawn, a little higher, nearer the eye and larger than a resting card. Its edges reach over its neighbours' resting slots, and those slots won over it.

The owner saw the result: moving the mouse on a hovered card, the card unzoomed, a neighbour zoomed, and back again, animating each time.

A test reproduces it on a full hand: from the zoomed card's centre to its right edge along its lower half, the points near the edge lie on the right neighbour's resting slot, and `pick` returned the neighbour there.

## Decision

`BoardScene.pick` asks the hovered card first. A hovered hand card (not on a clip, not dragged) keeps the hover while the ray meets it as drawn (zoomed) or its own resting slot. Only off both does the slot rule pick among the hand, and then everything else where it is drawn.

The hover still follows the pointer card by card: it moves to a neighbour once the pointer has left the zoomed card and is on that neighbour's slot.

## Consequences

- Moving the mouse anywhere on the zoomed card no longer unzooms it.
- `BoardSceneTest.theHoveredHandCardKeepsTheHoverWhereItsZoomCoversANeighboursSlot` fails without the change (the neighbour, at the edge) and passes with it. It checks that some of its points do lie on the neighbour's slot, so the test keeps testing the case, and that past the zoomed card the neighbour is picked.
- `theHandIsPickedByItsSlotsAtRestWhateverTheZoomCovers` (ADR 0079) still holds: every slot's centre picks its own card.
