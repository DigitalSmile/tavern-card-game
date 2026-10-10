# ADR 0154 — The special being placed, at the left

Status: Accepted (2026-10-10). The owner asked: "When using special cards, put them on screen on the left while user is thinking how to put it".

## Context

A special card is played by picking it up from the hand (a click or a drag) and clicking the board (ADR 0122). Its targets or row are then asked as a question answered on the board (ADR 0125). While the player aims it, the card is a small picked-up card in the hand, or already gone from the hand. What it does was on screen only while the pointer hovered it.

## Decision

1. **`MatchController.focusCard()`**: the special the human is placing, as the inspect view's `CardDetails`. That is the special picked up (`holdingSpecial`), or else the source of the pending question when that source is a special. Empty when the AI is to act, for units (they lie on the board while they ask), and otherwise.
2. **`FocusView`** (`#match-focus`) shows it at the left of the screen, under the round and the prompt and over the log and the cards played: the card's face (the inspect view's portrait, 260 × 373 px at 1920 wide), its name, its kind, and its ability with the keywords in gold. It sits on a plate: the kit's plain panel, or a leather plate without the art set. The plate stops the pointer, so a click on it never reaches the leader or a graveyard under it. It steps with the HUD's widths (200 × 287 px at 1600, 150 × 215 at 1280).
3. It is not drawn while a panel covers the board (the picker, the inspect view, the graveyard browser). The picker shows a Create effect's offers itself.

## Consequences

- An offscreen GPU picture at 1920 × 1080 with the real faces: Biting Frost picked up stands at the left with "Spawn Frost on an enemy row for 3 turns."
- Tests: `MatchControllerTest.aSpecialHeldOrAskingIsTheFocusCardAndAUnitIsNot` (on the starter decks: held, put back, its question answered; a unit held is not), `MatchScreenTest.aSpecialPickedUpStandsAtTheLeftUntilPutBack` (through the screen: a click picks it up and the plate names it at the left; Esc puts it back and the plate goes).
