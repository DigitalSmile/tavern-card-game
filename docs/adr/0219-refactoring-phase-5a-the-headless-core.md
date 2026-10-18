# ADR 0219 — Refactoring phase 5a: SplitMix, Elo, the tier bands, one headless match, the neutral Profile and waiting on a future

Status: Accepted (2026-10-18). Part of phase 5 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0218](0218-refactoring-phase-5f-the-apps-ui-pieces-and-the-msg-split.md).

## Context

ADR 0204's phase 5 table names six pieces of the headless core that exist in several copies:

- SplitMix64;
- the Elo formulas;
- the check of a tier's band;
- the loop that plays a whole match between two agents;
- the neutral stand-in Persona;
- waiting on a future and unwrapping its `ExecutionException`.

The roster's calibration rests on these. Its numbers must not move: seeds, random streams, Elo values, game outcomes, action caps and the scoring of a broken game.

## Decision

Before the change, throwaway tests recorded these outputs:

- the Trials' scores as raw double bits;
- `Probe`'s and `DeckBench`'s results;
- `CalibrationMain`'s ratings and the bands over a grid;
- six Series from `SeriesPlayer`, with the hashes of their replays;
- `Rating` and `RemoteScore` over about 14,000 cases;
- the seed functions.

Every output was the same after the change. Those tests are deleted; the new classes' own tests pin values.

### `rules.random.SplitMix`

`SplitMix` sits beside `Pcg32`. `GAMMA` is the constant, `mix(z)` the finaliser, and `at(seed, index)` is `mix(seed + (index + 1) · GAMMA)`.

Users:

- `MatchSeeds.of` and `RandomTargets`;
- roster's `Trials`, `SearchPass` and `DeckSearch` (roster's `Seeds` is deleted);
- `WordHash64`'s finaliser.

`ConsoleMatch` and `MatchConfig` multiply by the constant without mixing, which is not SplitMix, so they stay.

### `roster.rating.Elo`

- `expected(rating, opponent)` is the expected score.
- `difference(score)` is the rating gap of a score.
- `smoothed(points, games)` adds a win and a loss.
- `ofPoints(points, games)` gives the rating gap of points over games.

Users: `Rating`, `RemoteScore`, `DeckBench`, `Probe`, `CalibrationMain`. The expressions keep their order of evaluation. `EloFit`'s `400 · log10(strength)` is another quantity and stays.

### The tier band

`StrengthTier.contains(elo)`, `outside(elo)` and `outside(elo, margin)` replace `Bands.outside`. The tuning, `Bands` and `calibrate check` ask the tier. The copies agreed: T5 is open at the top, as game-flow 2.5 has it ("T5 2000 and up"). Only the retired `M10ExitTest` had closed it at 2200.

### `ai.match.HeadlessMatch`

`HeadlessMatch.play(engine, setup, first, second, options)` plays a match on the engine alone. It returns `Played`: the setup, the state, the actions, `over()`, `winner()` and `replay()`.

- **Options:** `onState(cap)` lets the agents choose on the state itself; `onCopies(cap)` gives them a copy, as a Match Host does.
- **Callers keep their own rules:**
  - `Trials`: 5,000 actions on the state; a broken or unfinished game counts 0.5.
  - `RoundRobin`: 10,000 on the state, and it reports a broken game.
  - `SeriesPlayer`: 5,000 on copies, and it fails a Series whose Match does not end. It used to start a `MatchHost` without audits, views or watchers, and plays on `HeadlessMatch` now.
- **Exceptions** reach the caller, who decides what a broken game counts.
- **Watching agents** hear every action, as on a host. No headless agent watches today (`Recall.NONE`).
- **Left:** `ConsoleMatch` (interactive), `AgentMatch` (checks legality after each action), `BatchRunner` and `AuditedMatch` (they need the host's audits), and rules' `RandomPlay` (below `:ai`).

The agents are made by the caller. That is the hook `M12ExitTest`'s scenario 3 waits for ([ADR 0208](0208-refactoring-phase-1a-retired-tests-and-tags.md)): a seat-agent function on `SeriesPlayer`, passed in through `RunServices`, lets a test choose the Series' agents. The Series part of phase 5 adds it.

### `roster.character.NeutralProfile`

`NeutralProfile(catalog).persona(deck, budget)` is the one neutral stand-in: no Values, no Flaws, the calibration's `BUDGET`.

- sim's copy is deleted. `Contestant.neutral` builds the round-robins' stand-ins from it for `Probe`, `DeckBench` and `CalibrationMain`.
- roster's `build.search.StandIn` is a thin user of it, package-private for `DeckSearch`.
- app's `StandIn`, which picks the Character shown as a plain AI's face, is something else and stays.

`DeckInputs`' digest of the round-robin code is anchored on `RoundRobin`, since sim's `NeutralProfile` is gone. A `decks.json` from before is therefore reported stale once ("other code") and played again. The fifth calibration run plays the decks anyway ([ADR 0206](0206-the-fourth-calibrations-outsiders.md)).

### `roster.concurrent.Waiting`

`Waiting` waits on a future. On failure it rethrows the cause by a rule: `NOTHING` (wrap every failure), `RUNTIME` or `UNCHECKED`, with each caller's message.

- `Trials` wraps every failure;
- `DeckSearch` rethrows runtime exceptions;
- `GameScheduler` rethrows unchecked ones as `IllegalStateException`.

The interrupt flag and a `CancellationException` behave as before.

## Consequences

- 25 tests more:
  - `SplitMixTest` 4, `EloTest` 3, `StrengthTierTest` 4 (with the band test moved from `BandsTest`);
  - `NeutralProfileTest` 3, `WaitingTest` 6, `HeadlessMatchTest` 6.
- The installed calibration, the pinned Elo values, `M12ExitTest`'s seed walk and the batch replays are unchanged.
- A new headless player of matches calls `HeadlessMatch.play` and chooses its cap and its scoring of a broken game.
