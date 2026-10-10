# ADR 0166 — M11 planned in five slices, and slice 1: the Series in `:tournament`

Status: Accepted (2026-10-10). Starts M11 of the plan (v1.0, [ADR 0086](0086-game-flow-adopted-milestones-replanned.md)), after M10 ([ADR 0165](0165-m10-slice-5-using-the-calibration-and-m10-done.md)).

## Context

The plan's M11 line: "`:tournament`: the Series controller (Bo1/3/5, Conquest, Lineups, Bans), Brackets (knockout seeded by Elo, league), the Tournament Controller running other Series on headless hosts in background threads, Cup bonus. Run store, Run hub, Cup result, next Cup, end of Run. Load's Saves tab. Presets Tavern Cup and High Stakes, and custom Cups." Exit: "a Run of two Classic Cups is played, saved and resumed at the Run hub and inside a Match."

Game-flow 7.3 gives the rules:

- **Series:** Bo1, Bo3 or Bo5 Conquest. A deck that wins a Match is retired, and an entrant wins by winning once with every deck left in its Lineup.
- **Lineups:** each deck of a different Home faction.
- **Bans:** a Character bans the player's deck with the best record in its Dossier, else the highest-rated.
- **Character Lineups:** in Classic, the Character's own deck, then other Predefined decks.
- **Other Series** are really played on headless hosts.

Five factions are released now (ADR 0109–0116), so Lineups of up to five decks and the Masters preset (16 entrants, Bo5, four decks, one Ban) are possible. Game-flow held them back until four factions were out.

## Plan

| Slice | Content |
|---|---|
| 1 | The Series, headless: the new `:tournament` module; Series formats, Lineups, Bans and Conquest as values; the Characters' Lineups, Bans and decks; a Series between two Characters played on Match Hosts from its seed. |
| 2 | Cups, headless: the field drawn from the Cup's seed by Tier range and faction (or hand-picked); knockout seeded by calibrated Elo with the player lowest, and league with its table; the presets Tavern Cup, High Stakes and Masters, and custom Cups; the Tournament Controller playing the other Series on background threads; Score per Match and the Cup bonus. |
| 3 | The Run: the Run as data (seed lineage, Mode, Cups played, the current Bracket and Lineups); saved in the profile after every Match; the Matches booked as the Random game's are (Score, Rating, Dossier); the next Cup, and the end of a Run writing its Score to the Record. |
| 4 | The screens: Tournament setup (Mode, preset or custom, seed); the Lineup picker with the decks' strengths; the Run hub (Bracket or table, the next opponent with Tier, Dossier and last known deck, Save and exit); a Series (Bans, each Match's deck, its result); the Cup result. The Dossier records the player's results per deck, for the Characters' Bans. |
| 5 | Load's Saves tab for Runs, resumed at the hub and inside a Match; watched Series as replays; the exit test (`M11ExitTest`). M11 done. |

Expansion slice 4b, the grand master (game-flow 6.6), comes after M11: he is invited once the player has won a Masters Cup.

## Decision (slice 1)

1. **`:tournament`**, a headless module on `:roster` and `:host`. It is game-flow's Series controller now and the Tournament Controller from slice 2. Its packages are `tournament.series`, `tournament.lineup` and `tournament.play`.
2. **`tournament.series`: the Series as values.**
   - `SeriesFormat(length, lineup, bans)`. The presets are `BO1` (1, 1, 0), `BO3` (3, 2, 0) and `BO5` (5, 4, 1). A custom format must leave exactly the wins it needs after its Bans (`lineup − bans = (length + 1) / 2`), with at most five decks, one per faction.
   - `Lineup`: one deck per Home faction, at least one deck.
   - `Series` is immutable; `ban` and `play` return the next one:
     - the Bans come before the first Match, each entrant taking decks from the other's Lineup;
     - `remaining(side)` is the Lineup less its banned decks and the decks that won;
     - a deck not remaining cannot be played;
     - the Series goes to whoever wins once with every remaining deck.
   - **Draws** (decided here; game-flow is silent):
     - a drawn Match retires no deck and is played again;
     - a Series stops at twice its length in Matches, and then goes to the entrant with more Matches won, else to entrant A;
     - A is always the entrant seeded higher, so a knockout always gets a winner.
3. **`tournament.lineup`: what a Character decides** (decided here within game-flow's rules).
   - **Lineup:** its own deck first, then from each other faction the deck nearest its own in calibrated strength (ADR 0107), nearest first, ties by the pool's order.
     - Game-flow says only "then other Predefined decks". Nearest in strength keeps a Character's Lineup about as strong as its own deck, so its Tier still describes it.
     - Taking each faction's strongest deck would put most Characters on `st-symbiosis` (2008).
     - The Lineup is deterministic, the same in every Cup.
   - **Ban:** the opposing Lineup's strongest deck. Game-flow first asks for the player's deck with the best record in the Character's Dossier. A Dossier keeps no results per deck yet, so slice 4 adds them for Series against the player. Between Characters there is no Dossier, and the strength decides.
   - **Deck for a Match:** its own deck while it remains, then its strongest deck left.
   - `CharacterProfile.withDeck(deck)`: the same Character on another deck of its Lineup, keeping its Values, Signature rules, Flaws and Budget, with that deck's Habits and Plan.
   - `DeckStrengths` reads the calibration's deck ratings. A deck it did not measure counts as 1500, the average.
4. **`tournament.play`: a Series between two Characters, headless.**
   - `SeriesPlayer.play(a, b, format, seed)`: the Lineups, then the Bans (A first), then each Match on a `MatchHost` with both Characters in Character Seats, on the decks they chose.
   - A sits in the first Seat in the first Match, and the Seats change every Match.
   - Match `i`'s seed is `MatchSeeds.of(seed, i)` (the SplitMix64 finaliser), so a Cup replays exactly from its seed.
   - The Characters think at `effort` times their iterations, with an optional clock for the time cap.
   - The result, `PlayedSeries`, is the finished Series with every Match's replay.
   - A Match that takes more than 5,000 actions throws: the calibration's 230,000 games ended long before that (ADR 0147).

## Consequences

- The Series rules are values with no thread or host in them, so the screens of slice 4 and the Tournament Controller of slice 2 drive the same `Series`.
- How long a Series at full effort takes, and so how the background Series keep up with the player's, is measured in slice 2.
- Tests:
  - `SeriesFormatTest`: the presets, custom formats, refused formats;
  - `SeriesTest`:
    - a Bo1 ending with its Match;
    - a winning deck retired, and the Series going to whoever wins with every deck;
    - a draw retiring nothing;
    - the limit going to more wins, else A;
    - the Bans first, one each, and a banned deck not playing;
    - one deck per faction in a Lineup;
  - `CharacterLineupsTest`:
    - own deck first, then nearest in strength;
    - every Character's four-deck Lineup, deterministic;
    - the strongest deck banned, own deck played first, then the strongest;
    - an unmeasured deck counted as average;
  - `SeriesPlayerTest`:
    - Velerad against Zyvik in a Bo5 at a fiftieth of their Budgets: one Ban each, three wins for the winner, every replay played to its end, no deck playing after its win;
    - the same seed playing the same Series;
    - unrelated Match seeds;
  - `RosterTest.aCharacterPlaysAnotherDeckOfItsLineupAsItself`.
