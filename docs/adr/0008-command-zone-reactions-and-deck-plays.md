# ADR 0008: Leaders and stratagems as instances, "Whenever" reactions, plays from the deck

Status: Accepted (M2, third slice, 2026-10-03). Builds on [ADR 0006](0006-effect-engine.md) and [ADR 0007](0007-turn-end-counters-and-placement.md).

## Context

The M1 TODO left Tactical Advantage ungranted and `UseLeader` illegal. Leader abilities and stratagems are Orders, and an effect needs a source instance. After those, the most common unscripted texts are "Whenever …" reactions (about 15 cards in Neutral, Northern Realms and Nilfgaard alone), "Play … from your deck" (Royal Decree, Marching Orders, Knighthood, Recruit) and "a random enemy unit". The owner also decided on 2026-10-03 that the dump's 14.4.0 values are the source of truth (ADR 0003).

## Decision

1. **Command zone.** `Zone.COMMAND` (appended) holds each player's leader ability and stratagem as card instances. They are created by `GameState.create` after both decks, so deck instance ids don't change. `GameState.leaderInstance(p)` and `stratagemInstance(p)` name them. The leader keeps its board data (charges, cooldown) in the command zone; the invariant checker allows that there only.

2. **Leader ability** = the leader script's Order, used with `UseLeader`. It needs no Zeal and cannot be Locked. It spends charges (back to back if it has several), counts as "using an Order" for reactions, never ends the turn, and keeps the turn open after the card while usable. Cooldowns tick at the owner's turn start like board orders.

3. **Stratagem.** At match start the coin flip winner's stratagem moves to the left end of their melee row (`CardMoved` COMMAND → MELEE). Its Order is usable from the first turn. It occupies a row slot, doesn't score (not a unit) and leaves with the board at round end. The other player's stratagem stays in the command zone. Orders are now offered for every board card, not only units.

4. **Reactions.** `CardScript.whenever(Reaction, ReactionAbility)` with kinds `UNIT_PLAYED`, `SPECIAL_PLAYED`, `ORDER_USED`, `BOOSTED`, `STATUS_GAINED` (Bleeding and Vitality included), `SHIELD_LOST` and `CARD_DRAWN`. After every resolved effect, and after the action-level events of a play or an order, `EffectResolver.reactions` maps the new events to `React(listener, …)` effects. The listeners are every card on either side's rows in board order whose script reacts and that isn't Locked; a card doesn't react to its own play. The reactions to a play resolve before its Deploy. The ability's callback filters "you"/"enemy"/"this unit" itself. Round-start draws happen outside the queue and cause no reactions.

5. **Random picks.** `EffectContext.random(options)` draws from the match PCG32. The PRNG is part of the state, so replays and hashes stay exact.

6. **Plays from the deck.** `PlayFromDeck(target, player)`: a special goes to the graveyard and resolves (`SpecialPlayed`, reactions). A unit opens the engine's own **placement choice** (`PendingChoice.PLACE_ROW`, options = `Row` ordinals with room, event `PlacementRequested`). The answer plays it to the right end of that row with `CardPlayed`, reactions and Deploy. It isn't the turn's card. `ShuffleIntoDeck` puts a card at a random deck position and resets it.

7. **Reference tags and a consistency check.** `ReferenceTags` (generated from card-import output) gives every scripted card its dump categories and keywords, so conditions like "a Knight" and "a unit with Deploy" work on reference definitions too. `ScriptRegistry.referenceMismatches(pool)` compares every reference definition with a real card pool. Against the 14.4.0 card-import output it reports 0 mismatches for all 91 scripts. Writing it caught one wrong power (Immortal Cavalry is 4, not 5).

## Consequences

- Golden replay hash changed (`00d61a2dd173a225` → `97eb34918e7d485d`). This is a rules change, not only layout: the vanilla golden match now starts with the coin flip winner's stratagem in a melee slot.
- 27 more scripts (91 in total: 3 leaders, 5 stratagems, 83 deck cards). The demo decks now use Shieldwall/Imprisonment and Tactical Advantage. Two 10,000-match batches (seeds 1, 2026) ran with 0 failures.
- New items to verify against the client are in docs/rules.md (28–33): reaction order against Deploy, consecutive leader charges, stratagem slot and lifetime, the row-only placement for deck plays (no position choice), round-start draws not triggering reactions, and Knighthood's Knight count.
- Still open: AI tier 1, Grace, Adrenaline, Devotion, Assimilate, Conspiracy, Seize, Poison, Transform, Duel, row effects, artifacts, counters ("Counter: 6"), and leader abilities that spawn and then address the spawned card (Mobilization).
