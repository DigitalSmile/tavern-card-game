# ADR 0075 — M7 planned in four slices, and slice 1: the profile, the collection and the deck builder's rules

Status: Accepted (M7, 2026-10-07). Starts M7, "Deck builder and collection" (plan section 11: "Browser, filters, validation, profile and deck persistence, free play"). M6 is done (ADR 0072–0074); what it still lacks waits on Goldberry (GB-019, GB-020).

## Context

The game opens straight into a match: the Northern Realms starter deck against the Nilfgaard one (`MatchSession.starter`). There is no main menu, no profile, no collection, and no way to make a deck.

What exists:

- `rules.deck.DeckValidator` already checks a `Deck` against a `RuleSet` and returns `DeckViolation`s: slot types, faction, at least 25 cards and 13 units, provisions (150 + the leader's bonus), copies (bronze ×2, gold ×1), and the coverage gate.
- `rules.replay.DeckList` is a deck as card ids. `cards.starter.StarterDecks` holds the two frozen starter decks (ADR 0013).
- `cards.pool.CardPool` and `PoolEntry.collectible()` (implemented and not a token) decide which cards may be deck-built.
- `app.settings` keeps the menu's settings in Java preferences (ADR 0048).

What the plan asks for:

- **Section 6, Collection:** a new profile starts with one starter deck of the player's choice. Wins add cards (M8). "The deck builder shows owned cards only."
- **Section 6, Free play:** all implemented cards, any opponent or faction, chosen difficulty and seed.
- **Section 9 and design system 9.3, screens:** main menu, profile (new game, starter deck choice), deck list, deck builder (collection grid left, deck list right, provision meter, unit count, validation line, filters), collection, free play setup.

A finding from the dump: Tactical Advantage (202140), everyone's default stratagem, is in the `NonOwnable` set, which the pool files as a token. The leader abilities are in ordinary sets (BaseSet, CrimsonCurse, Thronebreaker, Unmillable). The seven Neutral `NonOwnable` abilities cannot lead a deck anyway, since a leader needs a faction.

## Decision

### M7 in four slices

The owner delegated the scope (`tavern-decide-content`). The model comes first and is headless; the screens build on it.

| Slice | ADR | What |
|---|---|---|
| 1 | this | The profile model, headless: a new `:profile` module with the profile, the collection, the saved decks, the deck draft and the builder's rules (refusals, counters, validation line), the filters and orders, the profile file |
| 2 | — | The main menu and the profile: the game opens on a menu; a first run picks the starter deck; the deck list (select, new, rename, copy, delete); Play starts a match with the selected deck against the other starter deck (the roster comes in M8) |
| 3 | — | The deck builder screen: collection grid left (small pictures from the face cache), deck list right, leader and stratagem choice, provision meter, unit count, validation line, filters (type, color, provision, text) |
| 4 | — | The collection browser (every card of the pool, owned counts, filters) and free play: the builder over every implemented card, free-play decks, the setup (both decks, AI tier, seed) |

M7's exit: a player can build a deck from their collection, keep it, and play it; free play can pit any two implemented decks against each other.

### The `:profile` module

It sits between `:cards` and `:app`, depends on `:cards` (which brings `:rules` and `:json`), and knows nothing of Goldberry.

**`profile.collection.CardCollection`** holds owned copies by card id.

- Only main cards are counted.
- `CardCollection.EVERYTHING` owns every card without limit; free play builds from it.
- `add(id)` gives one more copy; M8's rewards will use it.

**`profile.deck`**

- `SavedDeck(name, DeckList)` is a deck as the profile keeps it: ids only, resolved when opened or played, so a deck survives a changed pool. A name is stripped and 1–32 characters long.
- `SavedDecks` is an ordered list plus the selected index. Adding selects the new deck. Removing keeps the selection on its deck, or moves it to the one before.
- `DeckDraft(name, leader, stratagem, cards)` is a deck being built, with resolved cards. The cards are kept in `CardOrder.CANONICAL` (provision descending, gold before bronze, then id). The same cards therefore always make the same `DeckList`, whatever order they were added in; the engine shuffles from the list's order, so this keeps replays stable.
- `DeckBuilder(RuleSet, CardPool, CardCollection)` holds the builder's rules:
  - **The leader comes first and fixes the faction**, as in the original. `factions()` lists the factions with an implemented faction leader. `leaders(faction)` and `stratagems(faction)` (its own and Neutral) list the choices. `defaultStratagem` is Tactical Advantage, else the first stratagem.
  - **Leaders and stratagems are not collected.** Every implemented one may be chosen, including one the dump calls non-ownable (Tactical Advantage). Tokens stay out of the main cards.
  - **`add` returns an `Edit`** (sealed: `Done(draft)` or `Refused(reason)`). The `Refusal`s come in check order:
    1. `NOT_COLLECTIBLE`: not in the pool, a token, or not implemented.
    2. `WRONG_SLOT`: a leader or stratagem offered as a main card.
    3. `OTHER_FACTION`: neither the deck's faction nor Neutral.
    4. `NOT_OWNED`: the collection holds no copy.
    5. `NO_COPIES_LEFT`: the rule's limit or the owned copies are reached.
    6. `DECK_FULL`: the deck already holds `MAX_CARDS` = 40 cards, where the original's builder stops.
    7. `NO_PROVISIONS`: the card costs more provisions than the deck has left.

    The builder refuses what would overspend, as the original does, so a deck built card by card never goes over its limit.
  - **Changing the leader** stays inside the faction and keeps the cards, so the limit may move under them; the validation line then says so. Changing the stratagem works the same way: no provision check, and the summary reports it.
  - **A draft may be kept while it is not legal yet**, as in the original; only a legal deck is played (slice 2).
  - `summary(draft)` is the `DeckSummary`: cards, units, provisions spent (main cards plus stratagem), the limit, and `DeckValidator`'s violations as the validation line.
  - `open(saved)` resolves a saved deck into an `Opened(draft, dropped)`. Cards that the pool, the faction or the collection no longer allow are dropped, one id per copy. A stratagem that is gone is replaced by the default. Provisions and size are not checked when opening; a deck over its limit opens whole and its summary says so. A deck whose leader can no longer lead opens as nothing (`Optional.empty()`).
  - `shelf(draft, query, names)` is the grid: the owned main cards of the deck's faction and Neutral that pass the query, dearest first. Each is a `ShelfCard(card, owned, inDeck, refusal)`, where `owned` is the owned copies capped by the rule's limit, so the grid can draw counts and dim what cannot be added.
- `Profile.starting(starter)`: the starter deck's main cards make the collection, and the starter deck is the one deck.

**`profile.browse`**

- `CardQuery` holds the filters: factions, types, colors, a provision range, text, owned only. An empty set lets everything through.
- The text matches when every word is in the card's name, in the player's language, or in one of its categories (English keys), in any case. Ability text is not searched: the builder's grid shows names, and a search over ability text would need the string tables in the model.
- `CardOrder.byCost(names)` is the builder's order: provision descending, gold before bronze, then name. `byName` is for the collection browser.

**`profile.store`**

- `ProfileStore` has `load()` and `save()`. `load()` returns a sealed `Loaded`: `Missing`, `Found(profile)` or `Unreadable(reason)`. `inMemory()` is for tests and for runs that must not touch the player's profile.
- `FileProfileStore` keeps one JSON file, written through a temp file and an atomic move (`JsonWriter.writeFile`).
  - **An unreadable profile is never overwritten.** `save` refuses while it is in the way. `setAside()` renames it to `profile.json.unreadable-<UTC time>` so that a new one can be saved. The menu (slice 2) will tell the player where it went.
- `ProfileCodec` writes schema 1: `schema`, `starter` (a faction as a word, `northern-realms`), `collection` (`[{card, copies}]`), `decks` and `freePlay` (`{selected, list: [{name, leader, stratagem, cards}]}`). A newer schema is unreadable, not misread.
- `ProfileLocation`: `-Dtavern.profile`, else `TAVERN_PROFILE`, else the platform's data directory: `$XDG_DATA_HOME/tavern/profile.json` (by default `~/.local/share/tavern/`) on Linux, `~/Library/Application Support/Tavern/` on macOS, `%APPDATA%\Tavern Card Game\` on Windows. The profile is game data, not a preference, so it does not join the settings in Java preferences.

### Language and features

The module uses records with compact constructors throughout, and sealed result types (`Edit`, `Loaded`) matched with record patterns (`instanceof Done(var draft)`, `instanceof Unreadable(var reason)`). It also uses qualified enum constants in switch labels, unnamed lambda parameters and Markdown doc comments. No preview features.

## Consequences

- The screens of slices 2–4 only call the model. Every rule of the builder is tested without a window.
- The engine still accepts any deck (`Deck`); the 40-card limit is the builder's, not a rule's.
- Profiles keep ids only. A new dump that changes a card's provisions or drops a card shows up when a deck is opened (`dropped`, violations), never as a broken file.
- Free-play decks live in the same profile, apart from the collection's decks, so a free-play deck never shows up as playable in the career.
- Tests: 62 in `:profile`. They cover the builder on a synthetic pool, the store in a temp directory, and the location rules. Against the dump, both starter decks open whole and legal from their own collection, and Tactical Advantage is the default stratagem.
