# ADR 0006: Effect engine, card scripts, orders and choices

Status: Accepted (M2, first slice, 2026-10-03) Superseded in part by [ADR 0017](0017-card-data-from-the-dump-at-runtime.md).

## Context

M1 left hooks for M2 (ADR 0004): an empty resolution queue, a `PendingChoice` record, declared but illegal `EndTurn`/`UseOrder`/`Choose` actions, and `AbilityScripts.NONE`. The card-import histogram (dump 14.4.0, 1,191 in-scope cards) sizes the work: `deploy` 540, `order` 334, `spawn` 225, row conditions (`melee` 128, `ranged` 115), `doomed` 103, `zeal` 100, `cooldown` 65, `armor` 62, `charge` 57, `deathwish` 43. The client's keyword definitions (from the string tables) settle the order rules. An Order can't be used for one turn after the unit is placed unless the unit has Zeal. Charge is the number of uses. Cooldown is the number of turns before reuse. Formation gives Zeal on the melee row and +1 on the ranged row.

The constraints from ADR 0004 still hold. The state must stay copyable and hashable at every action boundary (AI search, replays). Determinism is hard. Effects are immutable data.

## Decision

1. **Scripts are data plus lambdas, registered by card id.** `rules.script.CardScript` is a record: entry statuses (bit mask), optional `deploy`, `order` (`OrderSpec` + availability predicate + ability) and `deathwish` abilities, and a map of **choice steps**. It's built with a builder; one script instance serves every copy of the card. `CardScripts` is the lookup the engine needs. `:cards` implements it in `ScriptRegistry`, which is also the coverage gate's `AbilityScripts`. Scripts never mutate the state; they queue effects through `EffectContext`.

2. **Choices as (source, step), not closures.** `ctx.choose(step)` queues a `Choose` effect. When it resolves, the script's `Choice.targets` lists the options. The state stores `PendingChoice(player, options, source, step, zone, turnPlayer)`, which is all ints and enums. `Choose([option])` hands the option to the script's `Choice.chosen` for that step. No Java continuation survives an action boundary, so a state with a pending choice copies, hashes and replays like any other.

3. **Depth-first resolution.** Effects produced while resolving one effect are pushed to the **front** of the queue (`ResolutionQueue.pushFront`), keeping their order. A Deathwish therefore resolves before the remaining parts of the ability that killed the unit. That's the intuitive reading of the card text; the FIFO alternative would let a later "damage all" hit a unit before the Deathwish that should have boosted it. It's listed in docs/rules.md as item 14 to verify.

4. **Primitives** (sealed `rules.effect.Effect`, each with a stable FNV hash): `Fire(trigger)`, `Choose`, `Damage` (Shield blocks the whole instance; armor first unless ignored; 0 power destroys), `Boost`, `GainArmor`, `SetPower`, `Destroy`, `Banish`, `Move`, `GiveStatus`, `RemoveStatus`, `Spawn`, `Draw`. `EffectResolver` applies them. It also owns the shared board rules the engine uses: entering the board (statuses, charges, entered turn), leaving it (stat reset, board data cleared), destroying (Doomed → banished; Deathwish unless banished or Locked) and drawing.

5. **Board data in the column store.** `GameState` gained per-instance `statuses` (bit mask, `rules.status.Status`), `charges` (−1 unlimited), `cooldown` and `enteredTurn`, plus match-level `turn` and `cardPlayed`. All of it is copied and hashed. The invariant checker requires board data to be zero off the board.

6. **Turn flow.** Orders (any number) → one card (`PlayCard` for units, new `PlaySpecial` for specials) or `Pass` → more orders → `EndTurn`. The turn ends by itself once a card has been played and no order is usable. That keeps vanilla play (and the random agent) unchanged. A special goes to the graveyard (banished when its script is Doomed) before its effect resolves. Using an order spends a charge, sets the cooldown (ticked at the owner's turn start) and never ends the turn.

7. **Other player's choices.** A Deathwish of the other player's unit may ask that player. `activePlayer` becomes the chooser, and `PendingChoice.turnPlayer` returns the turn once everything has resolved.

8. **Reference definitions.** Each `ScriptedCard` carries a reference `CardDef` (dump 14.4.0 stats) and an English label. Demos, tests and the fuzzing batch then run without the dump. Real matches take definitions from `cards.json`.

9. **Shared test fixtures.** `Given`, `TestCards`, `TestScripts` and `RandomPlay` moved to the `:rules` `testFixtures` source set (`java-test-fixtures`), so the `:cards` and `:sim` tests build states the same way.

## Consequences

- The golden replay hash changed (`cabc585db718e2ce` → `b9726cea0fcd825d`) because the hash now covers the turn counter, the card-played flag and board data. The replayed match itself is unchanged.
- 38 cards are scripted (20 Neutral, 12 Northern Realms, 6 Nilfgaard), each with a behaviour test through the real engine. Two legal demo decks of them run 10,000 random-vs-random matches without invariant violations or replay mismatches in about 5 s (`./gradlew :sim:batch --args='10000 1'`).
- Not yet covered: multi-target choices ("damage 3 enemy units"), Summon, Spying/Disloyal, Bleeding/Vitality, Veil, Resilience, Purify, timers, "whenever …" triggers, artifacts, leader abilities and stratagems (Tactical Advantage). Cards needing them stay unscripted and fail the coverage gate, so they never reach a deck.
- A script bug (an unknown choice step, effects queued while listing targets, an endless loop past 100,000 effects) throws `IllegalStateException` instead of corrupting the state silently.
- Effects use instance ids. A script that spawns can't address the new instance in the same ability yet. If a card needs that, `Spawn` will have to report the id back through a follow-up step.
