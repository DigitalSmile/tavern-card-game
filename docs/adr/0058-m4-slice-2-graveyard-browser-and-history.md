# ADR 0058 — M4 slice 2: the graveyard browser and the history strip

Status: Accepted (M4, 2026-10-06). The second slice of the M4 plan in [ADR 0057](0057-m4-slice-1-card-picker.md). Amended by [ADR 0163](0163-graveyards-marked-and-lit-like-cards.md).

## Context

- Graveyards were piles on the board showing their top card and count (ADR 0046, ADR 0056). What else lay in them could only be guessed from the log.
- The log at the left edge said in text what was played, among everything else that happened.
- Design system 9.2:
  - "Graveyard and deck browser: overlay grid, filter by type".
  - "History strip: left edge, above the player leader; last 8 played cards as small thumbnails, hover inspects".

## Decision

1. **A click on a graveyard opens it** (`BoardLayout.pileAt`, `MatchScreen.graveyardAt`).
   - A primary click that hits no card, on a graveyard pile (within a card's half width and height of its centre on the surface), opens that side's graveyard. Graveyards are open to both players.
   - Decks are not browsable: their order is hidden. Their count is on their diamond (ADR 0056).
2. **The browser** (`app.match.browse`, `BrowseView`).
   - `Browser.graveyard(state, viewer, seat, filter, lexicon)` gives a `Browse`:
     - the title with the count ("Your graveyard (12)", "Enemy graveyard (3)");
     - a button per `CardFilter` with its count: All, Units, Specials (specials and stratagems), Artifacts;
     - the cards that pass, newest first, each with its numbers now.
   - The view sits on a scrim like the picker:
     - the filter on is outlined in gold;
     - the cards show in rows of six (130 × 187 faces with their names) inside a scroll;
     - Close.
   - A press on a card opens the inspect view over the browser.
   - `MatchController.inspect` now accepts a card in a graveyard as well as one face up on the table. The inspection closes when the card leaves both.
3. **The history strip** (`app.match.history`, `HistoryView`).
   - `PlayHistory.of(events, state)` takes every `CardPlayed` and `SpecialPlayed`, by either side. That includes cards a script plays from the deck, but not spawned or summoned ones. Each entry is kept with the numbers printed on the card when it was played.
   - `MatchController.history()` gives the newest eight, oldest first.
   - The strip sits at the left edge under the round and prompt: "Played", then thumbnails 46 × 66 in rows of four. Each is rimmed in its player's side colour (`side-player` or `side-opponent`).
   - A press inspects the card if the player may still see it (on the table or in a graveyard). Only the thumbnails stop the pointer. The text log moves down to make room.
4. **Faces.** The picker, the browser and the strip ask for their cards' portraits together (`portrayCards`). Faces no longer shown are let go.
5. **Texts**, in English and Russian: `BROWSE_YOUR_GRAVEYARD`, `BROWSE_ENEMY_GRAVEYARD`, `BROWSE_EMPTY`, `FILTER_*`, `HISTORY`.

## Rejected

- **Inspecting on hover in the strip.** Goldberry's `Pressable` has no hover callback, and an inspect view that opens and shuts as the pointer crosses the strip would cover the board. A press inspects; the hovered thumbnail's rim turns gold (`:hover` in `match.css`).
- **Replacing the text log with the strip.** The log says what each play did (boosts, damage, destroyed cards), which the thumbnails cannot. Both stay. The log may go once the board's VFX say it (M5).
- **Thumbnails composed small.** The face cache composes portraits at one size. At most 8 + the browser's cards are kept, and are let go as soon as they are not shown.

## Consequences

- Graveyards can be read, and the last plays are visible at a glance.
- Tests:
  - `BoardLayoutTest`: `pileAt`.
  - `BrowserTest`: newest first, the filters' counts, a filter applied, the other side's graveyard.
  - `PlayHistoryTest`: plays and specials count, spawns do not, the newest eight as printed with their seats.
  - `MatchControllerTest`: a play joins the history; a card in the graveyard can be inspected and browsed.
  - `BrowseViewTest`: filters, press, close, the empty text, the strip's thumbnails and press, nothing before the first play.
  - `MatchScreenTest`: a click on the opponent's graveyard opens the browser, and Close shuts it.
- Checked on the GPU: the strip with the cards played at seed 7 (`--autoplay`).
