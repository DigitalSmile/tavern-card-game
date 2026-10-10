# ADR 0178 — The Dossier's results per deck: the Characters' Bans and the Run hub

Status: Accepted (2026-10-10). The third of M11's follow-ups ([ADR 0170](0170-m11-slice-5-load-and-m11-done.md)). It extends the Dossier of [ADR 0100](0100-m9-slice-3-score-and-the-record.md) and the player's Series of [ADR 0168](0168-m11-slice-3-the-run.md).

## Context

Game-flow 7.3 says two things about the Dossier in a Tournament:

- **Bans:** "A Character bans the player deck with the best record in its Dossier, or the highest-rated deck if it has none."
- **Run hub:** it shows "the next opponent with Tier, Dossier and last known deck".

The Dossier kept the last deck the player played (the `decklist` key) but no results. So `CharacterChoices` banned the strongest deck every time, and the hub showed only the Character's Lineup.

## Decision

1. **The Dossier keeps how the player did with each deck** (`roster.dossier`):
   - `Dossier.decks` maps a deck to its `DeckRecord(matches, wins)`. A draw counts as a Match but not as a win.
   - A deck is keyed by its list with the cards in id order (`DeckRecord.key`). The order a deck was dealt in does not make it another deck.
   - `Dossier.record(MatchRead, keys)` records the Observation as before and, under `decklist`, adds the Match to the deck's record. `Booking.rate` uses it, so the Random game's Matches count as well as the Tournament's.
   - `Dossier.record(deck)` returns a deck's record.
   - The results go under the `decklist` key: a Character that remembers what the player plays also remembers how it went. A Character that does not remember decks keeps no results, and its Bans stay by strength. This follows game-flow's "if it has none".
2. **The Dossier's file** gets `decks`, an array of `{leader, stratagem, cards, matches, wins}`. It is left out when empty, and a deck listed twice is refused. Older Dossiers read with no results.
3. **The Ban** (`CharacterChoices.ban(lineup, records)`):
   - **Candidates:** only the decks the player has won with. A deck the player never won with is no threat.
   - **Order:** the best share of wins first, then the most wins, then the strongest.
   - **No wins with any deck:** the strongest deck, as before.
   - Characters' Bans of each other's decks are unchanged: they keep no Dossiers about each other.
4. **`tournament.lineup.DossierDecks(catalog, pool)`** reads a Dossier's decks as the pool's decks:
   - a Predefined deck's list and record;
   - `lastKnown`, the pool's deck the Character saw last (empty for a deck of the player's own);
   - `notes(dossier, lineup)`: the Dossier's Matches, the last deck, and the records of the player's Lineup decks it has seen.

   `PlayerSeries.begin` takes the Character's Dossier and bans by it. `RunServices.dossierDecks()` provides the helper, and `RunSession.notes()` returns the notes for the Series that is due.
5. **The Run hub** shows, under the next opponent:
   - "Zyvik's Dossier: 3 matches against you", or "Zyvik has no Dossier on you yet.";
   - "Last saw you play Blue Stripes", or "…a deck of your own";
   - "Your decks in it: Blue Stripes 1 of 2 won, …", for the Lineup's decks it has seen.

## Consequences

- A player who keeps winning with one deck sees it banned by Characters who remember decks. The hub says what each Character knows before the Series.
- Dossiers written before this have no results. They grow from the next Match.
- Tests:
  - `DossierTest`: results per deck whatever the order, draws, a Character that forgets decks, the codec, a deck by its key only, a deck listed twice refused;
  - `BookingTest`;
  - `DossierDecksTest`: pool decks known in any order, a deck of the player's own, the notes, and the Ban by best share, then wins, then strength, and by strength with no win;
  - `PlayerSeriesTest`: the Character bans the deck the player won with, else the strongest;
  - `RunHubViewTest`;
  - `TournamentFlowTest`: the hub's Dossier line.
- Next of M11's follow-ups: the Characters' Series as watchable replays.
