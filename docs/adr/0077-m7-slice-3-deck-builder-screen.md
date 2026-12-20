# ADR 0077 — M7 slice 3: the deck builder screen

Status: Accepted (M7, 2026-10-07). Third slice of M7's plan (ADR 0075).

## Context

ADR 0075 put the builder's rules in `:profile` (`DeckBuilder`: refusals, `DeckSummary`, `shelf`, `open`). ADR 0076 gave the game a main menu and a deck list, but the list could only copy, rename and delete existing decks.

The design system (9.3) describes the screen: "deck builder (collection grid left, deck list right, provision meter, unit count, validation line)". The plan (section 9) adds the filters.

The app already composes a card's portrait off the UI thread, with its numbers on the card database's frame. The inspect view, the picker and the graveyard browser draw it with `InspectView.Portrait`.

## Decision

### Entry points

- **The deck list gains "New deck" and an "Edit" button per deck.**
  - Edit is disabled for a deck whose leader can no longer lead.
  - New deck opens a page that lists the leaders of every faction the pool can build for (`DeckBuilder.factions()`, `leaders(faction)`). Choosing one opens the builder on an empty deck called "New Northern Realms deck" (`DECK_NEW_NAME`), with the faction's default stratagem.
- `HomeController`:
  - `create(name, leader)` and `edit(index)` (via `DeckBuilder.open`) return a `DeckEditor`.
  - `keep(editor)` saves the deck in place of the one it opened, or adds it and selects it. It returns false, keeping nothing, when the name is not a deck name.
- `Page` gains `NewDeck` and `Building`.

### `app.deck.DeckEditor`: the screen's model

The editor holds one draft and the grid's state:

- **The query and the page.** A new filter goes back to the first page, and pages are clamped to the grid.
- **The search as typed.** The query keeps its text stripped, but the search field must get back exactly what it holds, or every keystroke would reset its caret.
- **The last card refused, and why** (`Rejection(card, reason)`). The next edit clears it.

Its operations are `add`, `remove`, `cycleLeader` and `cycleStratagem` (stepping round the faction's list), `rename`, `saved()` (empty for a bad name) and `changed()`. It has no widgets, and the tests drive it on the dump.

### `app.deck.DeckBuilderView`: the screen

The screen fills the window with two panels in the menu's colours (`home.css`).

- **The grid (left)** shows a page of 18 cards, three rows of six. Each card shows:
  - its portrait with its printed numbers: `InspectView.Portrait`, now public, fed `Inspector.printed(def)`;
  - its name;
  - "copies in the deck / copies usable · cost".

  A card that cannot be added now is dimmed (`builder-card-off`). It can still be pressed, and the press says why in a line under the grid ("Every copy of Dandelion you may use is in the deck.", "Dandelion costs 9 provisions; 3 are left."), from a `REFUSAL_*` text per `Refusal`.

  Above the grid are the filters:
  - the type: one of all, units, specials, artifacts;
  - the color: gold or bronze;
  - the cost: 0–5, 6–8 or 9+;
  - the search over names and categories.

  The color and cost buttons toggle: pressing the one that is on lets every card through again. The first layout had separate "All" buttons for color and cost next to each other, which read as one control, so they were dropped.

  Under the grid, ◀ and ▶ turn the pages, with "Page 1 of 2" between them.
- **The deck (right)** shows, from top to bottom:
  - the name, in a `TextInput` of at most 32 characters;
  - the leader and the stratagem, each stepped with ◀ ▶;
  - "Provisions 142 / 165", red when over;
  - "Units 20 / 13" and "Cards 25 / 40";
  - the validation line (`DeckTexts`), green "Ready to play" or the first violation in red;
  - the cards, dearest first in the player's language, gold lines tinted, "×2" for pairs; pressing a line takes one copy out;
  - Save and Cancel.

  A save refused for the name says so under the field.

### Portraits

The grid asks `CardFaces.portrait` for each card it shows, the first time it shows it. The image comes back on the UI thread and is kept in a least-recently-used map of 72 portraits, four pages' worth. A whole collection of portraits at once (397 cards in free play) would be too much memory for a grid that shows 18. While a portrait is on its way, or without the art, the card is a dark frame with its power on a badge. `HomeScreen` therefore takes the faces and the label inks.

## Consequences

- A player can now make a deck from their collection, change it, and play it. With slice 2 that covers the plan's "profile and deck persistence" and "validation"; free play and the collection browser are slice 4.
- The card picture is the inspect view's portrait (twice the face cache's size), drawn smaller. A dedicated small picture would save composition time per card; nothing so far shows it is needed.
- Seen on an offscreen render with the real faces: the face cache with a test-owned UI executor, since an offscreen session does not run `Goldberry.ui()` tasks.
- Tests:
  - `DeckEditorTest`: 4, on the dump.
  - `HomeControllerTest.theBuilderMakesANewDeckOrChangesOne`.
  - `HomeScreenTest`, offscreen:
    - a new deck built and kept, with the filters toggled;
    - an edit taken out and cancelled, then saved illegal, so Play is off;
    - a dimmed card explaining itself on the first press.
