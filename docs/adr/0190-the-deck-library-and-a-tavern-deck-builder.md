# ADR 0190 — The deck library on the main menu and a deck builder laid out as tavern's

Status: Accepted (2026-10-11). Follows the deck builder of [ADR 0077](0077-m7-slice-3-deck-builder-screen.md), free play's decks of [ADR 0078](0078-m7-slice-4-collection-and-free-play.md), and the controls and art of [ADR 0189](0189-setup-pages-with-bars-crests-and-carousels.md).

## Context

The owner: "I need a deck builder from the main menu. Make it also more pretty and fancy, how it is made in real tavern."

The deck builder could only be reached through New game → Free play, from a list of the free-play decks under the setup, with Edit and Delete buttons on each and "New free-play deck" under them. The new deck's leader was chosen from 35 buttons in five rows. The builder itself:

- three rows of filter buttons over the grid;
- the leader and the stratagem as ◀ text ▶ lines;
- the counts as plain words;
- the deck's cards as flat bars.

Tavern Card Game's deck builder:

- **The deck list:** tall tiles over art, each with its faction's crest.
- **A new deck:** chosen by faction, then by leader ability, both as pictures.
- **The builder:** the collection at the left under a search and filter bar; at the right the leader ability on its banner, the counts, the provisions as a bar, and the deck's cards as strips over their art, the cost in a disc and the copies at the end.

## Decision

1. **The main menu's Decks** (`Flow.Decks`, between New game and Load). Esc and the cross go back to the main menu. A new deck goes up to the library, and the builder's Save and Cancel come back to it.
2. **The deck library** (`app.deck.DeckLibraryView`):
   - the free-play decks as tall tiles over their cover cards' art (the dearest gold unit, `MenuArt.cover`), each with its faction's crest, its name, its cards and provisions and its validation line, green or red;
   - pressing a tile opens the deck in the builder, and Delete under it lets the deck go. A deck whose leader is gone cannot be opened;
   - "New deck" is always the first tile;
   - the factions' crests above the tiles show one faction's decks, or all (a filter the page keeps while it is open).
   - The tiles keep the ids of free play's old list (`free-deck-<i>-row|edit|title|status|delete`, `free-new-deck`), so the tests followed them by their navigation alone.
3. **A new deck** (`app.deck.NewDeckView`): the faction by its crest (large rings), then its leader abilities as tiles over their art (`leader-<id>` as before). Pressing a leader opens the builder on the new deck.
4. **The builder** (`DeckBuilderView`, same model `DeckEditor`):
   - **The collection:** the search and three bars, type, color and cost, each with All. Colour and cost used to be cleared by pressing the chosen button again; now All does it.
   - Under each card a pip for each copy it may be used, lit for those in the deck (it was "1/2 · 9"). Cards rise under the pointer, and the pages are turned between round arrows.
   - The cards grow on a window 1,000 px high or more, since Goldberry's `@media` has `max-height` only: the default is the tall size, and smaller windows step down.
   - **The deck:** the leader ability on a banner over its art between round arrows; the stratagem; the name; cards, units and provisions on three plates, red when the deck is outside them; the provisions as a gold bar (Goldberry's `Progress`), red when over.
   - The deck's cards are strips over their art (`ArtCrop.STRIP`): the cost in a gold disc, the name, ×n, gold cards in a gold rim. They are pressed to take a copy out, as before.
   - The kit's list-entry frames on the deck's cards are gone from `kit.css`.
5. **Free play** no longer lists the decks. "Deck builder" beside Back leads to the library, and its carousels offer the playable free-play decks as before.
6. **New texts:** `HOME_DECKS`, `DECKS_TITLE`, `DECKS_NEW`, `DECKS_COUNTS`, `NEW_DECK_FACTION`, `BUILDER_LEADER_ABILITY`, `FREE_DECK_BUILDER`, in both languages.
7. **Tests:**
   - `DeckLibraryViewTest`.
   - In `FlowScreenTest`: the library's filter and free play's way to it, the builder's bars filtering the collection, the main menu's Decks, Esc through the library, the screen map's new steps, and a new deck by faction.
   - `ControlProbe.reveal` turns a scroll's wheel until an element is in view: the deck's strips are taller, and a cheap card sits below the fold at 1280×720.
   - `TournamentFlowTest` watches a Series that is in view rather than the first by slot. The hub's list of Series to watch scrolls with the latest first, so which ones are in view depends on how far the Characters' other Series got, and the test failed now and then (two runs of seven here).

## Consequences

- The deck builder is one step from the main menu, and the free-play decks have a page of their own. Free play is left with choosing and playing.
- The pages show the dump's art. Without it the tiles and strips are gradients with the words, as before ADR 0189.
- The strips cost a decode of the card's art each, once: about 17 ms on a virtual thread, kept by Goldberry's shared image loader at 440×140.
- The pages were pictured offscreen at 1920×1080, 1600×900 and 1280×720 (Russian at 1280×720) without overruns.
