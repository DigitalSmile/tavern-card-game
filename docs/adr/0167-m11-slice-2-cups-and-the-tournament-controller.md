# ADR 0167 — M11 slice 2: Cups, Brackets and the Tournament Controller

Status: Accepted (2026-10-10). Slice 2 of the plan in [ADR 0166](0166-m11-plan-and-slice-1-the-series.md).

## Context

Game-flow 7.3 describes Cups in four parts:

- **Presets:** the Tavern Cup (8 entrants, T1–T2, knockout, Bo1, one deck), High Stakes (8, T2–T3, knockout, Bo3 Conquest, two decks) and Masters (16, T3–T4, knockout, Bo5 Conquest, four decks, one Ban).
- **Custom Cups:** a field of 4, 8 or 16; opponents "hand-picked, filled by Tier range and faction, or random"; knockout or league, a league of up to 8.
- **Brackets:**
  - "Knockout. Seeded by calibrated Elo, the player lowest. Losing a Series ends the Cup for that entrant."
  - "League. Every pair plays one Series. The table is ordered by Series won, then Match difference, then Score."
  - "Other Series are really played. The Tournament Controller runs them on headless Match Hosts in background threads during the player's own Series, from the Cup seed."
- **Cup bonus** (game-flow 4.1): 500, 200 or 100 × `T̄` for the winner, the finalist or runner-up, and a semi-finalist, where `T̄` is the field's mean `T`.

Slice 1 left one question open: how long a Series takes at full strength.

## Decision

1. **Measured.** A Bo1 between two Characters at their full Budgets and time caps takes 1–11 s on one core: two T4s 6–11 s, two T1s 1–4 s, two T3s 4–5 s (Velerad–Josta, Aldert–Dodger, Cedric–Salma, two seeds each). A Bo5 between T4s plays at most ten Matches, so a minute or two.
   - A round of a Masters Cup has seven other Series, run side by side on background threads.
   - That fits easily into the time the player spends on their own Series.
   - So the other Series are played at full effort, as game-flow asks, not simulated.
   - They play by their Budgets' iterations alone, without the time cap (`SeriesPlayer`'s clock is null). The cap is there for a player waiting on a move, and nobody waits on these. Without it the search does the same on any machine, so a Series is a function of its seed and a Cup replays exactly (game-flow 7.3). In the measurement the cap of 3 s (T4) or 1.5 s cut almost no decision: about 0.1 s each.
2. **`tournament.cup`: the rules.**
   - `Entrant`: the player (`Entrant.PLAYER`), or `Seated(character)`, equal by id.
   - `TierRange`.
   - `FieldRule`: `HandPicked`, `ByTier(tiers, faction)` or `Anyone`.
   - `BracketKind`: knockout or league.
   - `CupRules(field, rule, bracket, format)` checks game-flow's limits: a field of 4, 8 or 16, a league of at most 8, a hand-picked field of exactly `field − 1` Characters.
   - `CupPreset`: the three presets. Masters is offered, since five factions are released (game-flow held it back until four).
   - `Field.draw`: the Characters besides the player, drawn without repeats from those who fit, by the Cup's seed. A hand-picked field is kept as chosen.
   - `Field.seeded`: the Characters by calibrated Elo, strongest first, ties by the roster's order, and the player last.
3. **`tournament.bracket`: the structures, as values.**
   - `Fixture(round, slot, a, b)`, with `a` the higher seed: Side A of its Series, which wins a Series with no winner (ADR 0166). `SeriesOutcome(winner, winsA, winsB, pointsA, pointsB)`, `Played`, `Placing`.
   - `Bracket` (sealed) schedules, records (only a pending Series), says when it is over, and gives the standings and placings.
   - `Knockout`:
     - The first round pairs the seeds in standard bracket order (1–8, 4–5, 2–7, 3–6 for eight), so the top two seeds meet only in the final.
     - Each later round is scheduled once the one before is played, pairing the winners of neighbouring Series.
     - Standings run by the round each entrant lost in, then by seed.
     - Placings: the winner, the losing finalist, and the losing semi-finalists.
   - `League`:
     - All of its rounds are scheduled by the circle method, and `pending` is the earliest round not yet played.
     - The table orders by Series won, then Match difference, then Score, then seed.
     - Placings: first is the winner, second the runner-up, third and fourth count as semi-finalists for the bonus (decided here; game-flow names semi-finalists only).
4. **`tournament.score`.**
   - `CupBonus`: game-flow's numbers, with `T̄` the mean `T` of the field's Characters.
   - `SeriesPoints`: a played Series as a Bracket counts it. Each entrant's Score is game-flow 4.1's per Match: at Normal, with no Stake, `T` the other entrant's Tier (the player's is their rating band), from `MatchReader` on each replay.
   - The Seat each entrant had in each Match is `PlayedSeries.player(side, index)`, the one convention `SeriesPlayer` plays by.
   - `:tournament` now depends on `:profile` for `Score` and `Result`.
5. **`tournament.control`: the Cup and the Tournament Controller.**
   - `Cup(rules, seed, characters, bracket)`, a value. `Cup.create` draws and seeds the field. It also gives the player's pending Series, the others pending, and each Series' seed (`MatchSeeds.of(cupSeed, fixture.index())`). A Cup replays exactly from its seed (game-flow 7.3: "Seed. Shown and editable").
   - `TournamentController`:
     - It hands every pending Series between Characters to an executor as soon as it is scheduled, and records each outcome when its Series ends, which may schedule the next round.
     - The player's Series is recorded from outside (`record`), and only the player's pending one can be.
     - `awaitOthers` waits until nothing between Characters runs.
     - The Characters' Series are kept with their replays (`watched`), to be watched in slice 5.
     - Once the player is out of a knockout, the rest of the Cup plays itself.
     - A Series that breaks goes to the higher seed without points, kept in `failures`. None should (ADR 0147).
     - `stop` drops the Series still running; the Cup goes on from where it stands.
   - The executor is the caller's. The game's, with its thread count and priority, comes with the Run in slice 3.

## Consequences

- A whole Cup can be played headless: `TournamentControllerTest` plays a Tavern Cup of eight with a Character standing in for the player. Because every Series follows from the Cup's seed, played without a clock, the Cup ends the same whatever order the threads finished in.
- The Score each Series records is the same formula the player's ladder books. The player's own Matches are still booked into the Record by the Run in slice 3.
- Tests:
  - `FieldTest`:
    - the presets are game-flow's;
    - a custom Cup keeps to the fields;
    - the field is drawn from its Tiers and faction by the seed, a field too large for its rule is refused, and a hand-picked field is kept as chosen;
    - seeding by calibrated Elo, the player last;
  - `BracketTest`:
    - the standard bracket order;
    - a knockout scheduling a round once the one before is played, the higher seed as A;
    - standings and placings;
    - a league playing every pair once, a round at a time, and its table's order;
  - `CupBonusTest`;
  - `TournamentControllerTest`:
    - a Tavern Cup played to the end twice from one seed, with the same standings, every Characters' Series kept and no failure;
    - only the player's Series recorded from outside;
    - each Series with its own seed.
