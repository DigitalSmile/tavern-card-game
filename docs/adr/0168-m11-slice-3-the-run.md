# ADR 0168 — M11 slice 3: the Run, saved after every Match

Status: Accepted (2026-10-10). Slice 3 of the plan in [ADR 0166](0166-m11-plan-and-slice-1-the-series.md), on the Cups of [ADR 0167](0167-m11-slice-2-cups-and-the-tournament-controller.md).

## Context

Game-flow on the Run:

- **Glossary:** "A saved game created by New game → Tournament: the Mode, one or more Cups in sequence…"
- **7.3, Cup result:** "the player either enters the next Cup, repeating setup steps 2 and 3 while … the seed lineage carry over, or ends the Run, which writes its Score to the Record."
- **7.3, Persistence:** "A Run is seed + Mode + rules + Cups played + current Bracket, Lineups and Pot … It saves after every Match; a Match in progress saves as in the plan. Load resumes at the Run hub or inside the Match."
- **4.1:** "A finished Run adds its Score to the ladder of its Mode." The Rating moves "after every Match against a calibrated Character".

So a Run's Match moves the Rating and the Character's Dossier at once, while its Score waits for the Run's end.

## Decision

1. **The Record.**
   - `Booking.rate(record, report)`: a Run's Match moves the Rating (`Ladders.withRating`) and grows the Character's Dossier, and returns the Score without booking it. `Booking.book`, the Random game's, is now `rate` plus the ladders.
   - `RunMatch(faction, points, won)`.
   - `Ladders.bookRun(mode, matches, bonus)`: a finished Run's Matches go on the Mode's total and, in Classic, on the ladder of each Match's deck faction; its Cup bonuses go on the total alone (`Standing.plusBonus`, no Match counted).
   - A Run left unfinished adds nothing to the ladders. Its Matches have moved the Rating, which is per Match by game-flow.
2. **`tournament.run`: the Run as values.**
   - `Run(seed, mode, finished, current, matches)`: Classic only (Modern is M12).
     - `enter` a Cup, `played` a Match, `finishCup` once the Cup is over.
     - `score()` is the Matches' Score and the Cup bonuses.
     - Each Cup's seed is `MatchSeeds.of(runSeed, cupsPlayed)`, the seed lineage.
   - `CurrentCup`: the Cup, the player's Lineup, the player's Series in progress with each side's Score in it so far, and the Match in progress (`MatchInProgress`: both decks and the replay so far).
   - `FinishedCup`: rules, seed, the standings' ids, the player's placing and bonus.
   - `PlayerSeries`: the player's side of a Series.
     - The Character across registers its Lineup and makes its Bans as against another Character (ADR 0166). The player bans and picks a deck for each Match.
     - Each Match's seed comes from the Series' as `SeriesPlayer`'s do.
     - The player sits in the first Seat, as in every match the game shows.
   - `Cup.create` keeps the Characters in seed order, the order the Run file restores.
3. **`tournament.run.store`: the Run file.**
   - `RunCodec`, schema 1, holds:
     - the entrants in seed order, and the Series played with their outcomes;
     - the player's Series as played, with both Lineups and the Bans;
     - the Match in progress as replay format 2.
   - Keeping these rather than recomputing them means a Run reads the same after the calibration or the Lineups' rules change.
   - `FileRunStore` keeps one Run in `run.json` beside the profile file. It writes through a temp file and an atomic move, as the profile does.
     - The Run is its own file because it is rewritten after every Match and holds a replay the profile need not carry.
     - An unreadable Run is a `RunStoreException`.
     - `RunStore.inMemory()` is for tests.
4. **`RunSession`: a Run being played.** It holds the Run, the Tournament Controller of its Cup, and the player's Series:
   - `enter(rules, lineup)` draws the Cup from the next seed and starts its other Series.
   - `awaitOthers`, `playerFixture`, `series` (begun with the Character's Bans), `ban`.
   - `nextMatch(deck)` gives a `MatchPlan`: the seed, both decks, the Character on its deck, and the saved Match when the Run goes on inside one.
   - `progress(plan, replay)` keeps the Match in progress (Save and exit).
   - `played(plan, replay, difficulty)`:
     - reads both sides of the replay;
     - rates the player's Match into the Record;
     - adds it to the Run and the Series, and counts the Character's Score at the player's rating band;
     - records the Series' outcome in the Cup when the Series ends.
   - `finishCup`, then `end`, which books the Run on the ladders and deletes the Run file.
   - It saves the Run after every Match, every Ban and every Cup. A Run taken up from its file starts its Cup's other Series again: they follow from the Cup's seed, so they come out the same (ADR 0167).
   - `RunServices` bundles the engine, roster, decks, calibration, the background effort, the profile store and the Run store.

## Consequences

- A whole Run is played headless: `RunSessionTest` plays two Cups, a knockout and a Bo3 league, with a Character standing in for the player.
  - The Run is left at the hub and inside a Match, and taken up from its file each time.
  - It ends with its Score on the Classic ladder and no Run file left.
  - This is the exit criterion's path without the screens. Slice 5 checks it through them.
- Only the player's Series is saved as it is played. The Characters' Series running when the game closes are played again from their seeds on the next start.
- Tests:
  - `BookingTest`:
    - a Run's Match moving the Rating and the Dossier and leaving the ladders;
    - a finished Run booked on the total and the factions, its bonus on the total, Modern without faction ladders;
  - `RunTest`: Cups entered one after another, standings and bonus kept, the seed lineage; a Lineup of the Cup's format;
  - `RunCodecTest`: a Run read back as written, at the hub and inside a Match; broken files refused; the file store keeping, deleting and refusing an unreadable Run;
  - `RunSessionTest`.
