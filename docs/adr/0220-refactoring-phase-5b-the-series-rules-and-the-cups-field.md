# ADR 0220 — Refactoring phase 5b: the Series rules, the Cup's field and the Series' seat agents

Status: Accepted (2026-10-18). The last part of phase 5 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0219](0219-refactoring-phase-5a-the-headless-core.md). Amends [ADR 0208](0208-refactoring-phase-1a-retired-tests-and-tags.md): `M12ExitTest`'s scenario 3 no longer walks Run seeds, and the class is no longer tagged `slow`.

## Context

ADR 0204 found two groups of copies:

- **The rules of a Series** (Bans, the Match winner, the Match Score, the agents' seeds) were copied across `tournament`'s `SeriesPlayer`, `RunSession` and `SeriesPoints` and `net`'s `SeriesHost`.
- **The rules of a Cup's field** (seeding, knockout sizes, the Characters drawn by Tier) were copied across `CupHost`, `GameSetup`, `LobbyServer` and the tournament's Cup.

`M12ExitTest`'s scenario 3 walked Run seeds until a Cup produced the outcome it needs. That made it slow, and every calibration install could move the first seed that worked. ADR 0219 left the hook it needed to this part: agents chosen by the test.

No outcome may move: Series results, seeds, Cup draws and seeding, scores, saves and the wire.

## Decision

Throwaway tests recorded the current code's outputs before the change:

- 36 Series from `SeriesPlayer`: Bans, Matches, replay hashes, points;
- `Cup.create` for 7 rule sets × 300 seeds;
- the lobby's drawn Characters and `CupHost`'s seeding over hundreds of fields;
- four whole lobby games over the wire, Character Bans among them;
- a Classic and a Modern Run through `RunSession`, down to the save.

Both runs after the change matched them byte for byte; the tests are deleted.

### `tournament.series.SeriesRules` and `tournament.score.MatchScoring`

- **`SeriesRules`**
  - `bans(series, side, ban)` makes every Ban a side has left.
  - `winner(result, side)` gives the Match winner from a side's result.
  - `winner(enginePlayer, first)` gives it from the engine's winner (−1 for a draw).
- **`MatchScoring`**
  - `score(read, opponent, declinedStake)` is a Character's Score at Normal difficulty.
  - `points(read, opponent)` is the same without a declined Stake.
- **`MatchSeeds.agent(seed, seat)`** is `seed · 31 + 1 + seat`. `SeriesPlayer` and `SeriesHost` computed the same.

Users: `SeriesPlayer`, `SeriesHost`, `RunSession`, `SeriesPoints` and `PlayerSeries.begin`.

Left as they are:

- the player's own Score in profile's `Booking`, which depends on difficulty and Rating;
- `RemoteScore` between people in `SeriesHost`;
- sim's `RoundRobin`, whose seeds are the same formula, outside these modules.

Differences between the copies, kept and documented:

- **Seats:** `SeriesPlayer` swaps the Seats every Match, `SeriesHost` keeps A first, and a Run seats the player first.
- **Ban order:** `SeriesPlayer` banned A, B, A, B and `SeriesHost` all of A's, then all of B's. Both now go through `bans` side by side. The outcome is the same, because a side's Bans take only from the other side's Lineup and choosing a Ban keeps no state.
- **The Match winner:** `SeriesPlayer` reads it from the engine; the others read it from a side's result.

### `tournament.cup.Field`

`Field` gains:

- `KNOCKOUTS` (4, 8, 16) and `knockout(entrants)`;
- `gathered(entrants, elo, bracket)`: a gathered field seeded by Elo, ties in the order given, filled with byes;
- `added(named, tiers, roster, random)`: the Characters a host adds by name or by Tier;
- `characters(entrants)`: a field's Characters.

Users:

- `CupRules.fits` (its `FIELDS` removed) and `GameSetup` (its `KNOCKOUT_FIELDS` removed);
- `CupHost.seeded`, now a thin adapter;
- `LobbyServer.characters`, a pattern switch over the picks;
- `Cup` and `RunCodec`.

The league sizes stay two rules: 4, 6 or 8 for one player, 3 to 8 with a bye for a hosted Cup.

### The Series' seat agents

`tournament.play.SeatAgents` is the agent playing a Character's Seat: `(profile, agentSeed, seat) -> Agent`. `SeatAgents.characters(engine, effort, clock)`, the Character's own agent, is the game's.

- `SeriesPlayer` and `RunServices` take one in place of the effort and clock. Their former constructors stay, so the app is unchanged.
- In net, `CharacterPlay.agents(engine)` replaces `agent(...)`.

`M12ExitTest`'s scenario 3 plays the seed scenario 2 plays. Irina's agent plays her units and passes only when she has none, and every other Character passes at once. So she reaches and wins the semi-final against the player as the scenario needs, on one seed:

- `SCENARIO_3_FROM`, `TRIES` and the seed walk are gone;
- the "why it did not play" answers are assertions;
- without the hook, the same seed fails at the semi-final, which shows the hook is what makes the scenario play;
- scenario 3 takes 1.2 s, not 19 s. The class takes about 4 s and runs in `test`.

### JDK 25 spot fixes

The `Entrant.Seated` downcasts in `Cup`, `RunCodec` (through `Field.characters`), `PlayerSeries.opponent` and `TournamentController` are pattern switches. `PlayerSeries.opponent` given a bye now throws `IllegalArgumentException` instead of a `ClassCastException`.

## Consequences

- tournament has 13 tests more (106 → 119 in `test`, with `M12ExitTest`'s two moved there from `slowTest`):
  - `SeriesRulesTest` 4, `MatchScoringTest` 2, `SeatAgentsTest` 2;
  - `SeriesPlayerTest` 2, `FieldTest` 3.
- A calibration install no longer moves `M12ExitTest`.
- Phase 5 is done. Phase 6, the god classes, follows.
