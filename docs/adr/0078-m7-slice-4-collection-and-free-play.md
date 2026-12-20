# ADR 0078 — M7 slice 4: the collection browser and free play

Status: Accepted (M7, 2026-10-07). Last slice of M7's plan (ADR 0075); M7 is done with it.

## Context

The plan's M7 is "Browser, filters, validation, profile and deck persistence, free play". Slices 1–3 (ADR 0075–0077) gave the game a profile, the main menu, the deck list and the deck builder. Still missing:

- **The collection browser** (plan section 9: "collection browser"). It shows every card there is to collect and what the player owns. M8's rewards will fill it.
- **Free play** (plan section 6): "all implemented cards, any Opponent or faction, chosen difficulty and seed. Also the development and test mode." ADR 0075 already gave the profile a second deck list, `freePlay`, built from `CardCollection.EVERYTHING`.

## Decision

### The model

- **`profile.browse.Catalogue`** lists the pool's collectible units, specials and artifacts of every faction, Neutral included. Leaders and stratagems are not collected (ADR 0075). It answers:
  - `factions()`, `size()`, and `owned(collection)`, the number of different cards owned;
  - `list(collection, query, names)`: `CollectionCard(card, copies)` by faction, then dearest first. It respects `CardQuery.ownedOnly`, which slice 1 kept for this.

  The dump's pool has 557 such cards today.
- **`app.deck.CardGrid`** holds the filters and the page of a card grid: the query, the search as typed, and the page, kept within the grid. Both the builder's `DeckEditor` and the browser use it, so the paging rules are written once.
- **`app.deck.CollectionBrowser`** is the browser's model: the catalogue, the collection and a `CardGrid`.
- **`app.deck.DeckKind`** is `COLLECTION` or `FREE_PLAY`: which of the profile's lists a deck belongs to. `DeckEditor` carries it.
- `HomeController` takes a kind where it matters:
  - `builder(kind)`: free play builds over `EVERYTHING`;
  - `decks(kind)`, `create(kind, …)`, `edit(kind, index)`, `delete(kind, index)`;
  - `keep(editor)` goes to the editor's list.

  **Free play may delete its last deck**, while the collection keeps one. The collection-only methods of slice 2 stay as shorthands.
- **`HomeController.freePlayChoices()`** lists what free play can put on either side, each a `DeckChoice(name, faction, deck, origin)`, in this order: the starter decks, the playable free-play decks, then the playable decks of the collection.

### The screens

- **The main menu** gains "Collection" and "Free play" under Decks.
- **The collection** fills the window. Its head says "You own 19 of 557 cards". Under it are the filters:
  - the faction (all, or one);
  - the builder's type, color and cost filters and its search;
  - "Owned only".

  The grid shows 18 cards a page, each with its portrait, its name and "×2" or "Not owned"; unowned cards are dimmed. Pressing a card does nothing yet. Back returns to the menu.
- **Free play** is one panel:
  - "Your deck" and "Opponent's deck", one button per choice, labelled "Siege Engineers (Northern Realms) · starter", "· your deck" or "· free play". The origin is said because a copy of a starter deck has the starter's name. Yours defaults to the first choice, the opponent to the first choice of another faction.
  - The AI: "Random moves" (tier 0) or "Thinks a turn ahead" (tier 1, the default).
  - The seed: a digits-only field, blank for a new seed.
  - Play.
  - The free-play decks, each with its validation line, Edit and Delete, and "New free-play deck". That goes through the leader page and the builder over every implemented card, and back to free play.
- **`HomeScreen.MatchStart`** gains `tier` and `seed`. Play from the main menu passes neither and uses the game's `--ai` and a new seed. `TavernApp` plays a free-play start against its tier, with its seed for the first match only. "New match" from the match menu then deals a new seed, as `--seed` does.

### Small fixes found on the renders

- Long card names ("Temple of Melitele: Congregation") wrapped over the line under them in the grids. Names are now one line with an ellipsis (`white-space: nowrap; text-overflow: ellipsis`).

## Consequences

- **M7 is done.** Every item of its plan line is in:
  - the browser and the filters;
  - validation: the builder's refusals and validation line;
  - profile and deck persistence;
  - free play.
- M8 adds rewards to the collection (`CardCollection.add`) and an opponent roster in place of "the other starter deck".
- Free play doubles as the test mode the plan wants: any two decks, a chosen AI and a fixed seed.
- Checked on offscreen renders with the real faces (the collection, free play).
- Tests:
  - `CatalogueTest`: 2, on the synthetic pool.
  - `CollectionBrowserTest`: 2, on the dump.
  - `HomeControllerTest.freePlayDecksAreBuiltFromEveryCardAndKeptApart`.
  - `HomeScreenTest`, offscreen:
    - the collection's count, its "Owned only" filter and Back;
    - free play: a deck built from every card and kept apart, the opponent and AI chosen, the seed typed with a letter refused, and the start carrying the choices.
