# ADR 0012: Artifacts, plays from other zones, cooldowns, Create into hand or deck, Transform, Initiative

Status: Accepted (M2, sixth slice, 2026-10-03). Builds on [ADR 0011](0011-create-row-choices-and-standard-cards.md).

## Context

427 in-scope cards with ability text were unscripted after the fifth slice. Bucketing their texts showed where primitives were missing:

| Bucket | Cards |
|---|---|
| "from your deck" | 111 |
| "from your hand" | 51 |
| artifacts (not playable at all) | 37 |
| graveyard | 27 |
| Transform | 22 |
| cooldown reduction / Resupply | 13 |
| Initiative | 5 |

`playOutsideHand` (ADR 0011) already plays any card that isn't in the hand, which made most of these cheap.

## Decision

1. **Artifacts.** A scripted artifact is played like a unit: `PlayCard` onto a row, taking a slot, as the turn's card.
   - It has no power, doesn't score, and unit target lists (`Board.units`) skip it.
   - Orders, turn-end abilities, reactions, Resilience and round-end clearing work as for units.
   - Playing one emits `CardPlayed` and fires the new reaction `ARTIFACT_PLAYED`, not `UNIT_PLAYED`. Assimilate and Resupply listen to it.
   - An unscripted artifact is still unplayable.
   - `ScriptedCard.artifact(...)` builds the reference definitions.

2. **Plays from other zones.** The new effect `PlayFromZone(target, player, zone)` plays a hand or graveyard card like a deck card. A graveyard card can come from either side; it is played for the ability's controller and keeps its owner. It is never the turn's card. The script calls are `ctx.playFromHand` and `ctx.playFromGraveyard`, next to the existing `ctx.playFromDeck`.

3. **Cooldowns.**
   - `ChangeCooldown` (`ctx.reduceCooldown`, event `CooldownChanged`) never goes below 0.
   - `Abilities.resupply(builder)` adds "whenever you play a Warfare card (special or artifact), reduce this card's Cooldown by 1".
   - "Crew: Set the Cooldown to n" is a reduction right after the Order sets its cooldown.

4. **Create into the hand or deck.**
   - `CreateInto(cardId, player, zone)`: into the hand (lost if the hand is full), or into the deck at a random position (match PRNG). `CardCreated` is emitted.
   - `ctx.chooseCard(step)` is a Create that offers every candidate in order, without the random draw: "Spawn and play a base copy of a bronze Soldier from your starting deck".
   - `Sources.cards(ids…)` is a fixed list of candidates.

5. **Transform.** `Transform(target, cardId)` and the low-level `GameState.setDef`, with the event `CardTransformed`.
   - The instance becomes a base copy of the card in place, with the new card's power and armor.
   - On the board it enters anew: the new card's statuses, charges and timer, and the entered turn is now.
   - "Without changing power" scripts set the old power back afterwards.

6. **Initiative.** `GameState.orderUsed()` is set by `UseOrder`/`UseLeader` and cleared at every turn start. The flag is hashed. `Conditions.initiative` reads it.

7. **70 scripts** in `NeutralUtilityCards`, `NorthernRealmsUtilityCards` and `NilfgaardUtilityCards`, each with a behaviour test. That makes 284 in total, all matching the 14.4.0 pool.
   - Artifacts: Thunderbolt, Petri's Philter, Armory, Garrison, Portal.
   - Graveyard plays: Necromancy, Renew, Hanmarvyn's Blue Dream, Experimental Remedy.
   - Deck and hand plays: Avallac'h, Geralt: Quen, Menno, John Natalis, Vernon Roche, Prince Villem, Dandelion: Poet, Magne Division, Fercart, Unicorn/Chironex.
   - Transform: Dudu, Prize-Winning Cow/Chort, Ethereal, Letho: Kingslayer, Slave Infantry, Cursed Knight, Griffin Witcher Adept, Botchling/Lubberkin.
   - Cooldowns and Resupply: Winch, Siege Support, Reinforced Ballista, Carroballista, Kerack Frigate, Foltest's Pride, Battering Ram, War Chariot, Rivian Pikeman.
   - Charges: Fire Scorpion, Hefty Helge, Lyrian Arbalest, Cintrian Spellweaver, Vysogota.
   - Initiative: Scorch, Blizzard.
   - And others.

8. **`DeckSet.UTILITY`** (`UtilityDecks`) for the console and the batches.

## Consequences

- Golden replay hash changed (`1df2ce5816b87dfd` → `0c1be2d2df591de5`) because the order-used flag is hashed. The match is unchanged.
- New items to verify in docs/rules.md (53–58): artifact slots, zone plays, Transform and Zeal, Cow Carcass's turn, Portal positions, Initiative without Fee/Spring.
- Still missing:
  - start-of-turn and start-of-round triggers (Berengar, Phoenix, Echo, evolve);
  - "look at the top n" and moving cards within the deck;
  - two-step choices that depend on the first answer;
  - Create with a status on the created card;
  - Counter, Infused, Patience, Flanking, row effects, Scenarios;
  - leader abilities beyond the three scripted ones.
