# ADR 0215 — Refactoring phase 5d: one home for the board's neighbours, the card statuses and the script list

Status: Accepted (2026-10-18). Part of phase 5 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0214](0214-refactoring-phase-4-build-logic.md). Amended by [ADR 0230](0230-refactoring-phase-8-the-card-files-by-set.md): the scripts are filed by set and `ScriptSources`' new order is pinned.

## Context

Phase 5 gives each piece of logic that exists in several copies one home. Its rows are done in parts, each with its own ADR; this one covers rules and cards, where ADR 0204 found:

- the neighbours of a unit, worked out in `Board`, three times in `EffectResolver` and in a Skellige script;
- the reads of Bleeding and Frost, copied across the card scripts;
- `cards.script.common.Conditions` importing two constants from `neutral`;
- the script classes, listed once in `ScriptRegistry` and again in `ScriptRegistryTest.SOURCES`.

Game behaviour must not change at all: every effect, event order and random draw, the GameState hash and the replays.

## Decision

### The board's neighbours

`rules.query.Board` gains:

- `leftOf(state, id)` beside `rightOf`;
- the index helpers `leftAt(units, index)` and `rightAt(units, index)`. They give the id next to a position among a row's units, or -1 at either end and for the index -1 of a card that is not among them.

`adjacent`, `rightOf`, `EffectResolver`'s `destroy` and `destroyed`, and Svalblod Cultist use them. `SkelligeCrimsonCurseCards.leftOf` is deleted.

One difference between the copies is kept on purpose:

- **In `destroyed`,** a card that is not a unit, such as an artifact, gets the row's first unit as its Deathwish's right neighbour.
- **In `destroy`,** the Deathblow's neighbours of such a card are none.

A comment says so, and `DeathwishNeighboursTest` pins it.

Not merged, because they mean something else:

- `EffectResolver.nextToArtifact` and Flanking's `neighbours`, which count every card of the zone, not only units;
- `SkelligeWayOfTheWitcherCards.adjacentUnits`, which takes the zone's neighbours and then keeps the units;
- Commander's Horn's window, which is five units wide.

### Card statuses

`cards.script.common.Statuses` gains:

- `bleeding(state, id)`: Vitality below 0. It replaces the copies in Monsters' base set, Blood Moon and Crimson Curse.
- `bleedingTurns(state, id)`: `max(0, -vitality)`. This is Skellige's (Sigvald's) reading, kept as a method of its own because it differs.
- `frostTurns(state, side, row)`: there were three identical copies, not two, in Monsters' base set, Cursed Toad and Master Mirror.

### `common` no longer imports `neutral`

`Conditions` defines `CIRI_NOVA` and `GOLDEN_NEKKER`, as it already did `ODRIN`. The neutral classes' constants are `= Conditions.X`.

### One script list

`cards.script.ScriptSources.ALL` lists the 94 script classes, each with its faction and its cards, in the registry's registration order. The order matters: the cards keep it. `ScriptRegistry.standard()` reads the list, and `ScriptRegistryTest` checks the registry against it. `ScriptSourcesTest` checks that each class is listed once and that the registry holds the list's scripts in order.

### JDK 25 spot fixes

- **`Engine`:** `opensAbility` and the queueing in `enqueue` are pattern switches.
- **`EffectResolver`:** the two `Reaction` chains in `listen` are the `EnumSet` constants `OWN_PLAY` and `HEARD_ABOUT_ITSELF`.
- **`ScriptRegistry`:** its map is a `SequencedMap`, made with `Collections.unmodifiableSequencedMap`.
- **Unused catch parameters:** rules and cards had none left to replace with `_`.
- **`CardEffects:125`'s `toList()`:** it is in render, outside this part.

## Consequences

- 8 tests more:
  - `BoardTest` 3;
  - `DeathwishNeighboursTest` 1;
  - the new `StatusesTest` and `ScriptSourcesTest` 2 each.
- `ReplayRunnerTest`'s golden hashes and the batch replays are unchanged.
- A new script class is added to `ScriptSources.ALL` only.
