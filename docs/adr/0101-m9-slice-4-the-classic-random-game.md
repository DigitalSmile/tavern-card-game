# ADR 0101 — M9 slice 4: the Classic Random game

Status: Accepted (M9, 2026-10-08). Slice 4 of the plan in [ADR 0098](0098-m9-plan-and-slice-1-the-deck-pool.md).

## Context

Game-flow 7.4 describes the Random game: a game setup with Mode and optional filters (opponent Tier, faction), a roll, a deck screen with reroll and adjust, one Bo1 Series against the Character, and a result with Score, the Rating update and "again". In Classic the player's deck is a random Predefined deck. The Dossier is on. Slices 2 and 3 provided the Characters with their Personas, Score, the Record and the booking ([ADR 0099](0099-m9-slice-2-the-characters-and-the-character-seat.md), [ADR 0100](0100-m9-slice-3-score-and-the-record.md)). Modern needs the Deck builder (AI), which is M12.

## Decision

### The roll

`profile.random` (headless):

- `RandomFilters(tier, faction)`: both optional.
- `Roll(opponent, deck)`: the Character and the player's Predefined deck; `withDeck` adjusts.
- `Roller.roll(record, filters, random)`. The opponent comes from the Characters that pass the filters, drawn uniformly:
  - a Tier filter takes its Tier; without one, the roll stays within one Tier of the player's Classic rating band;
  - the faction filter takes the Characters who play that faction;
  - the last two opponents are left out (`Record.recent`, kept newest first in the profile file's `record.recent`).

  If that leaves nobody, the recent opponents may come again; if it still leaves nobody and no Tier filter is set, the band no longer holds. A filter nobody passes (T5 before the grand master) rolls nothing, and the page says so. The player's deck is a random Predefined deck of a random faction.

A new player (900, band T1) meets the four T1 and seven T2 Characters. Until M10 calibrates the Elos, the band follows the placeholder Rating of ADR 0100.

### The page

New game → Random game is no longer locked (`Flow.RandomGame`, up to New game). `app.random.RandomGameView` shows, top to bottom:

- Classic, and "Modern · not yet";
- the player's Classic rating and band;
- the Tier filter (Any and the Tiers the roster has) and the faction filter (Any and the roster's factions);
- the rolled opponent, "Zyvik, Kaedweni sergeant · T2 · plays Kaedweni Siege", with every Signature rule ("Rule: …") and Flaw ("Weakness: …") in the player's language;
- the player's deck, by faction and name: pressing another adjusts it;
- Reroll and Play.

`RandomGameSetup` holds the choices without widgets; a filter change rolls anew. The page was looked at offscreen at 1280 × 720 and 1600 × 900, in both languages, with nothing overrunning.

### The match and the booking

Play starts a match whose `MatchStart.random` holds the roll and the filters. The Character is seated with `Opponent.of(character, dossier)`, so it plays against the player with what its Dossier holds (Renuald's threshold).

- `MatchController.onEnd(book)`: when the session is over, `book` gets the replay once. The lines it returns go under the result's rounds (`MatchResult.notes`, `MatchHud.NOTE-i`). A controller without a hook books nothing, so free play is unchanged.
- `ClassicBooking` reads the replay from the player's Seat (`MatchReader`), books it with `Booking`, and puts the opponent among the recent ones, in one `ProfileStore.update`. The banner then says "Score: 162 points against Zyvik (T2)" and "Classic rating: 900 → 927 (T1)". A profile that cannot be written books nothing; the banner still shows the Score against an empty Record, and says that the profile could not keep the match.
- "Again" is the banner's New match. `RandomGameRun` gives the first match the page's roll, and each next one a new roll under the same filters against the Record as the last booking left it, so the last opponents sit out and the Rating's band moves.
- Leaving the match goes back to the page it started from (free play or the Random game), which reads the profile again and rolls anew.

A Bo1 Series is one match, so the Series has no structure of its own until the Tournament (M11).

### Checks

- `profile`: `RollerTest` (a new player's candidates, the band moving, the filters, the recent opponents and the fallback, 200 rolls covering every candidate, `Record.recent`), `ProfileCodecTest` (`recent` round trip).
- `app`: `RandomGameTest` (a finished session booked: ladders, Rating, Dossier, recent, banner lines; an unreadable profile kept unchanged; the setup's filters and adjust; "again" rolls anew), `MatchControllerTest` (the end books once, a hook set after the end books at once, no hook books nothing), `MatchScreenTest` (the banner shows the booked line), `FlowScreenTest` (New game opens the Random game; filters, adjust, Play's start with the roll and the Character; back to the page; the Tier filter's buttons), `RandomGameMatchTest` (`TavernApp`'s Random game with a temporary profile: the rolled match ends, is booked into the file and says so; again starts the next).

## Consequences

- Slice 5 saves the unfinished Random game (seed, decks, Intents, the Character) and resumes it.
- Modern's Random game (a deck from the Deck builder, AI) comes with M12; its Mode button stays locked.
- The roll's band rests on placeholder Elos until M10.
