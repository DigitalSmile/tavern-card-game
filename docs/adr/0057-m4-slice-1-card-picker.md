# ADR 0057 — M4 plan, and slice 1: the card picker for the mulligan and card choices

Status: Accepted (M4, 2026-10-06). The owner's "start M4" after ADR 0056. Amended by [ADR 0151](0151-the-mulligan-reads-out-its-cards.md).

## Context

The plan's M4, "Complete match UX", lists:

- the mulligan screen;
- target and card choices;
- the graveyard browser;
- leader and order activation;
- round transitions;
- the result screen;
- the inspect view;
- the history log.

After M3:

- The inspect view (ADR 0050) and the result screen (ADR 0046) exist. Leaders and Orders are used by a click on the card or a panel button (ADR 0046).
- The mulligan is played by clicking hand cards on the board while a prompt in the top left says so. Done is in the action panel.
- A choice whose options are on the table (a row card, a card in the player's own hand) is answered by a click on the marked card.
- A choice whose options are not on the table has only text buttons in the action panel ("Kaedweni Knight (your graveyard)", a Create offer's name): a card in a deck or graveyard, the opponent's hand, or a Create effect's offers. The player picks a card they cannot see.

Design system 9.2:

- Mulligan: "Cards in 575, 186, 1225×709; finish button 755, 1000, 219×40; Board dimmed and blurred".
- Choice popup: "Cards in 390, 220, 1120×640; title at the top center; Up to 10 cards at hand scale, confirm/skip".

## Decision

### The plan for M4

The slices and their order are decided here. Each slice gets its own ADR and commit.

1. **Slice 1 (this ADR): the card picker.** One widget serves both the mulligan and the choices of cards off the table.
2. **Slice 2: the graveyard browser and the history strip.**
   - A click on a graveyard opens a grid of its cards, filtered by type. A deck shows only its count, since its order is hidden.
   - The history strip at the left edge shows the last 8 played cards as thumbnails, in place of the text log; hovering one inspects it.
3. **Slice 3: round transitions and the leader control.**
   - Round transitions: the board's sweep to the graveyards (30 ms stagger), the score compare, and the order of the result banner and the crown (design system 7).
   - The leader control: the ability's name on hover and a charge badge.

### Slice 1

1. **What the picker shows** (`app.match.pick`):
   - `Picks.of(state, viewer, legal, lexicon, catalog)` is a pure function. It returns a `Pick` (kind, title, prompt, `PickCard`s, commands), or empty when the picker is down.
   - **Mulligan**, while it is the viewer's:
     - the hand in order;
     - each card pressable while it is a legal `Mulligan`. A card with no replacement left in the deck, or every card once no swaps are left, is shown but cannot be pressed;
     - Done (`EndMulligan`).
   - **Choice**, while it is the viewer's, when the question is about cards the table does not let them click:
     - a Create effect's offers (`ChoiceKind.CARD`, card ids from the engine's catalog, shown with their printed numbers);
     - or a target with any option neither on a row nor in the viewer's hand.
     - Every option is then a card, with its numbers now. An optional question adds Skip (`DECLINE`).
     - The title is the question ("Shupe: choose a card to create"); the prompt says how many picks are left.
   - Row and yes/no questions stay in the action panel. A choice among cards the player can click stays on the board.
   - `MatchController.pick()` gives it while the human is to act. `MatchSession.catalog()` and `Engine.catalog()` give the card definitions for Create offers.
   - `Inspector.stats` and `Inspector.printed` give the numbers on a card.
2. **How it looks** (`PickView`, `match.css`):
   - A scrim dims the board and stops the pointer.
   - A panel shows the title, the prompt, and the cards in rows of five (a full hand in two rows). Each card is a Goldberry `Pressable`: its artwork face with its numbers, the inspect view's portrait (ADR 0055), with its name under it. It is disabled, and faded by the theme, when it cannot be picked or while an animation plays.
   - The commands sit under the cards, with "Look at the board", which hides the picker.
   - Hidden, the picker leaves one button, "Back to the choice", by the Menu button. While it is hidden the action panel shows the same commands as before, and the board's clicks work as before.
3. **In the screen**:
   - The picker comes up when the board is still, so it waits for the opening's coin and deal. Once up, it stays through the swaps' animations and goes when the mulligan or choice ends.
   - The action panel is left out while the picker shows the same commands.
   - The picker is layered under the Menu, the inspect view and the menu panel.
   - The cards' faces are asked for from the face cache's worker as the pick changes. Faces of cards the pick no longer shows are let go.
4. **Texts**, in English and Russian: `PICK_MULLIGAN`, `PICK_MULLIGAN_PROMPT`, `PICK_CHOICE_PROMPT`, `PICK_CHOICE_PROMPT_MANY`, `PICK_HIDE`, `PICK_SHOW`.

## Rejected

- **The picker as cards in the 3D scene** (flown up from the hand into a camera-facing layer). It would need a scene layer over a dimmed board, which the shaders do not have. Its text and buttons would still be widgets. The portraits are the same faces at twice the board's resolution.
- **Blurring the board.** Blur is a post effect of M5 (design system 6). The scrim dims it.
- **A picker for every choice.** A target on the rows is clearer where it lies, and the board marks it already.
- **Confirming each pick.** A press picks, as a click on the board does. Skip is the way out of an optional question.

## Consequences

- The mulligan is played on a screen of the hand's faces, and choices of unseen cards show the cards.
- Tests:
  - `PicksTest`: the mulligan's cards, actions and Done; cards that cannot be swapped; the opponent's moves; a graveyard target with Skip; on-table, row and yes/no choices stay off the picker; Create offers as printed; several picks.
  - `PickViewTest`: ten cards in two rows of five; a press submits; a card that cannot be picked and a busy picker refuse; hide and show.
  - `MatchScreenTest`: the mulligan played on the picker, hidden and shown again, gone after Done. The inspect test hides the picker first.
- Checked on the GPU: the round 1 mulligan over the dimmed board at seed 7 (`--frames=700`).
