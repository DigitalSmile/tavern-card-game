# ADR 0227 — Refactoring phase 6.2: a read-only GameView for the scripts, and GameState over column stores

Status: Accepted (2026-10-18). Item 2 of phase 6 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0226](0226-refactoring-phase-6-6-the-game-as-a-composition-root.md).

## Context

Two problems with `rules.state.GameState`:

- **The scripts' access.** The card scripts read the match through `EffectContext.state()`, at 1,078 calls on 1,023 lines. Nothing kept them from changing the state behind the effects' back.
- **Its size.** `GameState` (1,345 lines) listed every one of its fields three times by hand: in the constructor, the copy constructor and `hashInto`.

The behaviour must not change, and neither may the hash. The hash's order of fields is part of the replay format.

## Decision

### `GameView`

`rules.state.GameView` is every pure read of `GameState`, about 75 methods:

- the match's flow and each player's reads;
- the pending choice;
- every instance's reads;
- the row effects and the zones.

It offers no random generator, queue, memo, copy, hash or setter. `GameState` implements it.

`EffectContext.state()`, `CardScript`'s three functional interfaces and `rules.query.Board`'s reads take a `GameView`. In cards, every `GameState` type is now a `GameView`: the common helpers, the keyword helpers and the scripts' private helpers, in 54 files. Almost every call site reads the view unchanged.

The one way scripts changed the state was the random tie-break. `Board.highestOne`, `lowestOne` and `pickTied` draw from the state's generator under the `RANDOM_TIES` variant.

- These three take the `GameState` now.
- Scripts reach them through `EffectContext`'s methods of the same names, which delegate, so the draws happen at the same moment.
- 32 calls changed. The compiler found every one, and no other change of state surfaced.

### The column stores

`GameState` (965 lines) is the facade over four package-private stores of `rules.state`. Each has its own constructor, copy and hash:

| Store | Lines | Holds |
|---|---|---|
| `InstanceColumns` | 314 | the instances: their definitions and 22 per-instance columns, what they remember, the category names, the memo of definitions |
| `Zones` | 98 | the zones' lists per side, and the row effects with their turns |
| `PlayerTable` | 115 | each player's leader and stratagem, passes, round wins, mulligans, round scores, the turn's totals, Create offers, plays, the cards spied, times played |
| `TurnState` | 78 | phase, round, turn, the turn's play and Order, the active, first and round-starting player, the result, the turn's Orders, Patience growth |

`GameState` keeps:

- the rules, the generator, the queue and the pending choice;
- the logic across stores (moving and swapping cards, row scores, the turn's totals, the leader's uses);
- its public API.

The hash's format interleaves the stores' fields, so each store hashes its parts where the format puts them. `hashInto` reads as the format's table of contents:

1. the generator;
2. the flow;
3. the players;
4. the row effects;
5. the result;
6. the instances' columns;
7. the turn's Orders and Patience;
8. the category names;
9. the zones' lists;
10. the queue and the pending choice.

`IntList.putInto` and `putSortedInto` replace the hashing helpers.

## Consequences

- **The check:** the throwaway digest of ADR 0222 again played 40 random matches per deck set (23 sets), under the standard rules and every variant: about 170,000 actions. It digested every action, event list, `hash()` and `searchKey()`, switching to a fresh `copy()` every seventh step. All 46 digests were the same after the view, after the stores, and on the final code. `ReplayRunnerTest`'s golden hash and the batch replays are unchanged.
- **The copy's cost is the same.** Old and new were measured interleaved in one JVM on a turn-12 position:

  | Position | `copy()` old → new (median) | `searchKey()` old → new |
  |---|---|---|
  | 54 instances | 1,415 → 1,401 ns | 1,683 → 1,679 ns |
  | 60 instances | 1,284 → 1,266 ns | 1,821 → 1,822 ns |

- **Tests:** 19 more in rules (420 → 439):
  - `InstanceColumnsTest` 5, `ZonesTest` 3, `PlayerTableTest` 3, `TurnStateTest` 4;
  - `GameViewTest` 2: no mutator, and copies out;
  - `EffectContextTest` 2.
- **A new field** goes into its store, and its hash into the place the format gives it. A new read for scripts goes into `GameView`.
