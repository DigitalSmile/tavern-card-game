# ADR 0222 — Refactoring phase 6.1: the effect resolver as a facade over its parts

Status: Accepted (2026-10-18). Item 1 of phase 6 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0221](0221-refactoring-phase-6-4-the-board-scene-and-the-renderers-frame.md).

## Context

`rules.effect.EffectResolver` was 2,315 lines: the sealed switch over every effect, and every effect's work. That covered power, zones, statuses, counters, choices, row effects, the turn's hooks, who hears an event, and handing control to scripts. Behaviour must not change at all: every effect, event order and random draw, the GameState hash and the replays.

## Decision

`EffectResolver` (425 lines) is a facade over package-private parts of `rules.effect`:

| Part | Lines | Holds |
|---|---|---|
| `ResolverPart` | 138 | the sealed base: the one `ScriptTable`, the catalog and the infusions, and the lookups and place checks every part uses |
| `ReactionDispatcher` | 315 | who hears what: the reactions to an event, moves, Graces, the listeners on the rows, in the zones and in infusions |
| `AbilityRunner` | 119 | handing control to scripts: triggers, continuations, infusions, Deathblows, Graces, reactions |
| `BoardLifecycle` | 344 | entering and leaving the board: placing, destroying, flipping, summoning, spawning, playing from elsewhere |
| `CombatOps` | 302 | power, armor and Vitality: damage, boosts, healing, duels |
| `StatusOps` | 116 | statuses, purifying, infusing, categories |
| `CounterOps` | 97 | cooldowns, counters, charges, Orders reset, timers |
| `ZoneOps` | 357 | drawing, creating, transforming, moving between zones, the deck's order, discarding |
| `ChoiceOps` | 223 | choices, Create, immunity and defence |
| `RowEffects` | 154 | row effects: spawning, ticks, bonuses, hits, turns, clearing |
| `TurnCycle` | 225 | the turn's, round's and game's queued hooks and the turn's end |

How the parts are built:

- **Wiring, without cycles:**
  - the dispatcher is built from the tables;
  - the ability runner, the lifecycle and the counters are built over the dispatcher;
  - combat over the dispatcher and the lifecycle;
  - statuses, zones and choices over the lifecycle;
  - row effects and the turn cycle over the dispatcher and combat.
- **Four parts more than the plan's six** (`AbilityRunner`, `StatusOps`, `CounterOps`, `TurnCycle`): their effects fit none of the six. Folding the turn's end into the lifecycle would have made a cycle with combat.
- **A sealed base class, not composition:** the moved bodies stay as they were. Every part shares the one `ScriptTable` instance, which the memo of a match's scripts is keyed on.
- **What stays in the facade:** the sealed `resolve` switch, which delegates, with the few arms that were one-liners. Every public method is now a one-line delegator, with its doc kept.
- **Unchanged:** the public API and `EffectContext`, so cards, ai, sim and host did not change.

The method bodies moved unchanged. The only edits are access and the calls that name a part (`lifecycle.destroy`, `combat.damage`). A comparison of the old file's lines with the new files found only signatures, those qualified calls and the switch's delegating arms.

## Consequences

- **The check:** before the change, a throwaway test played 40 random matches per deck set (23 sets), under the standard rules and with every variant. It digested every state hash and event list, about 170,000 actions. All 46 digests were the same after the change. `ReplayRunnerTest`'s golden hash and the batch replays are unchanged.
- **Tests:** 7 more in rules (413 → 420): `ResolverPartTest` 3 and `ReactionDispatcherTest` 4.
- **A new effect** gets its arm in `resolve` and its work in the part it belongs to.
- **Item 2 follows:** the read-only `GameView` for scripts and `GameState`'s column stores.
