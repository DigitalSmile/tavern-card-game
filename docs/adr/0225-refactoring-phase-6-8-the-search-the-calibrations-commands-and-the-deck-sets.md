# ADR 0225 — Refactoring phase 6.8: the tree search in parts, the calibration's commands, the deck sets as data

Status: Accepted (2026-10-18). Item 8 of phase 6 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0224](0224-refactoring-phase-6-5-the-flow-pages-and-the-match-screens-parts.md).

## Context

ADR 0204's last god-class item gathers four long classes:

- `ai.tree.TreeSearch` (482 lines);
- `CalibrationMain`, whose `main` was 155 lines of argument parsing and running;
- sim's `DeckSet`, with two switches of 23 arms each;
- render's `EffectLibrary.of`, a 161-line switch.

The search's decisions and the calibration's numbers must not move: choices, random streams, iteration counts, floating-point order, and the calibration's arguments, outputs, files and exit codes.

## Decision

Throwaway baselines recorded, before and after:

- the search's results (action, iterations, every root visit with its exact mean) at 159 positions, under 6 seeds, 5 conducts, 4 budgets and 4 risks, with the tree's advance and pondering;
- 56 whole Character matches with every recall;
- every deck set's decks at 22 seeds;
- every effect of the library;
- the calibration's commands: `check`, `check-decks`, `probe`, `ladder`, `bench`, a whole `decks` run of 780 games, and four broken command lines.

All were byte-identical; the baselines are deleted.

### `TreeSearch`

`TreeSearch` (174 lines) is the facade: its constructors, the searches, pondering, the `Visit` and `Result` records and the constants. The rest is in parts:

- **`Tree`** (52 lines, public) is the reusable tree, which it was inside `TreeSearch`. `follows(state)` and `advance(before, action, after)` are its own now. `SearchAgent` uses it.
- **`Descent`** (201 lines) is one search's walk. It was the inner `Run`, and is copied verbatim, so the random streams and the arithmetic's order are as they were.
- **`RootChoice`** (129 lines) picks at the root by the `Conduct`: the result, the pick, the worst case, units first.
- **`Risk`** (33 lines) is the risk value: its range check, its weight, which visits it considers, and the score `mean + weight · value · spread`.

### `CalibrationMain`

`CalibrationMain`'s `main` is 9 lines: time, header, parse, load the data, run, "done in". `Command` (409 lines) is a sealed interface:

- `parse(args)`;
- one record per subcommand: `Tune` (its start: Tiers, Rungs, FromDecks or Resume), `Apply`, `Bench`, `Measure`, `Decks`, `CheckDecks`, `All`, `Check`, `Climb` (`ladder`) and `Mirror` (`probe`);
- `run(session)`.

`Climb` and `Mirror` are named so that they do not hide the classes `Ladder` and `Probe`. The runners' command lines parse as before, and `CommandTest` checks them.

Two changes of order:

- A bad command line fails before the cards are loaded, with the same output and exit code.
- `probe` reads its deck ids when it runs.

### `DeckSet`

Each constant carries its two decks as functions of the match seed, and the switches are gone. `deck0()` and `deck1()` are the decks at seed 0. Every set now checks that the card data is there; the three rotating sets used to skip that check.

### `EffectLibrary.of`

The switch is now 30 arms over one method per class. Its API is unchanged.

### JDK 25 spot fixes

- `CharacterProfile`'s Signature rules are read with a pattern switch with guards.
- `BatchRunner`'s deck constructor checks before it calls `this(…)`, which is a flexible constructor body.

## Consequences

- 10 tests more:
  - `RiskTest` 3 and `RootChoiceTest` 2;
  - `CommandTest` 4;
  - `DeckSetTest` 1.
- `ConductTest` tests `RootChoice` and `Risk` now, and `RecallTest` tests `Tree`.
- A `decks.json` from before reads as played on other code, as after any change of the code. The fifth calibration run plays the decks anyway.
- Phase 6 has items 2, 3 and 6 left: `GameState` with the scripts' `GameView`, `CardScript` with `RuleSet`, and `TavernApp`.
