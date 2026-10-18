# ADR 0228 — Refactoring phase 6.3: a card script's abilities by trigger, RuleSet's withers, one effect type, a typed memo

Status: Accepted (2026-10-18). Item 3 of phase 6 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0227](0227-refactoring-phase-6-2-the-scripts-game-view-and-the-states-column-stores.md). Phase 6 is done.

## Context

Four leftovers in rules:

- `CardScript` held one `Optional<Ability>` component per trigger, 11 of them, beside the rest of its 30 components.
- `RuleSet` has 17 positional components, and a variant of a rule set was built by repeating all of them.
- `QueuedEffect` had one implementation, `Effect`.
- The memo of a match's scripts was held as an untyped object and cast where it was read.

Behaviour and hashes must not change. `RuleSet`'s components are written on the wire and into replays, so they stay as they are.

## Decision

- **`rules.script.TriggerAbilities`** holds a script's abilities by trigger. It is an immutable wrapper over an `EnumMap`, for the 11 plain triggers.
  - Order, Timer, Deathblow and Grace keep their own components.
  - `get(trigger)` hands out one `Optional` made up front per trigger, as `ScriptTable` does per card, and `has(trigger)` reads a bit mask.
  - `CardScript` goes from 30 components to 20, and `has` and `ability` keep their exhaustive switches.
  - The builder API the 94 script classes use is unchanged. Four tests read an ability through `has` and `ability` now.
  - Nothing iterated the old components. The engine's hot path, `ScriptTable`'s masks, is unchanged.
- **`RuleSet`** gains a wither for each of its 17 components and `withVariants`; `with(RuleVariant...)` uses it. The tests that built variants positionally use the withers. `ReplayFormat`'s parser still builds one positionally from what it read. The components, their order and the constructors are untouched.
- **`QueuedEffect` is dropped.**
  - `stableHash()` is declared on `Effect`, and `ResolutionQueue` holds `Effect`s.
  - The engine loses an impossible check.
  - `rules.resolution` now depends on `rules.effect`.
- **`rules.script.MatchScripts`** is the typed memo of what a match's cards hear from each zone and whether one has a Grace. It was a private record in `ReactionDispatcher`. `GameState` stores it typed, and the dispatcher's lazy making and its identity check on the script table are as before. `rules.state` now depends on `rules.script`.

## Consequences

- **The check:** the throwaway digest of ADR 0222 again played 40 random matches per deck set, under the standard rules and every variant: 170,496 actions. All 46 digests were the same. `ReplayRunnerTest` and the batch replays pass.
- **Lookup cost,** old and new interleaved in one JVM: 1,191 scripts × 15 triggers × 400 repetitions, the median of 31 rounds, 3 runs:

  | Lookup | Old | New |
  |---|---|---|
  | `CardScript.has` | 2.6–3.1 ns | 3.1–3.8 ns |
  | `CardScript.ability` | 4.8–5.7 ns | 4.8–6.0 ns |

  A plain `EnumMap` with `Optional.ofNullable` was up to twice as slow, which is why the wrapper makes its Optionals up front. A batch of 8 tier-1 matches took the same time within noise.
- **Tests:** 6 more in rules (439 → 445): `TriggerAbilitiesTest` 3, and one each in `CardScriptTest`, `RuleSetTest` and `MatchScriptsTest`.
- **Phase 6 is done:** ADRs 0221–0228. Phase 7 (the wire and save codecs) is under way, and phase 8 (the card files' layout) follows.
