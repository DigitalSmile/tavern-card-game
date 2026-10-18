# ADR 0027 — The Way of the Witcher set (M2 slice 15)

Status: Accepted (M2, 2026-10-05)

## Context

After the Crimson Curse (ADR 0024), the Way of the Witcher expansion had the most unscripted
in-scope cards that form a group: 21 across the three factions, mostly the Griffin and Viper
schools and their Adrenaline witchers. Its Adepts, Griffin Witcher, Witcher Student, Alzur, Geralt:
Quen, Coën and Target Practice were scripted in earlier batches. Nearly everything the remaining
cards say maps onto existing primitives: Adrenaline and Formation (`Conditions`, `Abilities`),
Create from a fixed list (`Sources.cards`), random creation, Transform, deck moves, row choices,
Deathblow on a special, reactions from the deck and the graveyard, and the round end. One thing was
missing: Idarran of Ulivo reacts to Spawns ("The first time you Spawn a unit … each turn"), and
no reaction covered them.

## Decision

1. **New engine piece:** reaction `UNIT_SPAWNED`, appended to the enum, from the `CardSpawned`
   event.
   - Player: the side the card landed on. Subject: the new card, which sees its own Spawn too.
   - "Spawn and play" creates and plays a card, so it stays a play (`UNIT_PLAYED`), not a Spawn.
   - Test: `SpawnReactionTest` in `:rules`.
2. **Scope:** 19 scripts.
   - `NeutralWayOfTheWitcherCards`: Snowdrop, Cosimo Malaspina, Idarran of Ulivo, Selective
     Mutation, Madoc.
   - `NilfgaardWayOfTheWitcherCards`: Ivar Evil-Eye, Gorthur Gvaed, Kolgrim, Warritt the
     All-Seeing, Viper Witcher, Viper Witcher Mentor, Viper Witcher Alchemist, Coated Weapons.
   - `NorthernRealmsWayOfTheWitcherCards`: Erland of Larvik, Archgriffin, Kaer Seren, Keldar,
     Griffin Witcher Mentor, Griffin Witcher Ranger.

   Deferred:
   - Maxii van Dekkar ("You may shuffle your deck"), until optional choices exist, like Cintrian
     Envoy.
   - Vypper. He moves into the opponent's graveyard at the end of the round, acts there at the end
     of his controller's turns, and summons himself to an enemy row. That needs a move into the
     other player's graveyard and a Summon from a graveyard onto the other side, two primitives for
     one card.
3. **Small conventions:**
   - Idarran keeps the turn of his last copy in the counter (`GameState.turn()`, both players'
     turns counted), so "the first time each turn" needs no new state.
   - Snowdrop's continuation carries the hand size before her draws, so "the same number" is the
     number of cards that actually arrived.
   - "A Token" is a card of the Token category (as for Toxicologist before).
   - A card's boost is its power above its base power, wherever it is (Archgriffin, Erland, Griffin
     Witcher Ranger).
4. **Demo decks:** `DeckSet.WAY_OF_THE_WITCHER` (`WayOfTheWitcherDecks`, `--decks way-of-the-witcher`).
   - Northern Realms "Griffin School": the Griffin witchers with Kaer Seren, Erland, Archgriffin,
     Keldar and Coën, plus Snowdrop, Cosimo and Idarran with Selective Mutation's Students.
   - Nilfgaard "Viper School": the Viper witchers and Coated Weapons with Gorthur Gvaed, Ivar,
     Kolgrim and Warritt, Eskel, Vesemir and Lambert for Adrenaline, and Madoc with Moon Dust and
     Red Haze for his Bombs.
5. **Interpretations** (rules.md items 137–150, to verify against the client).
6. **Docs fixes found on the way:** the "current limits" in rules.md still listed `Order (Grace n)`
   (done in ADR 0024) and changing row-effect durations (done in ADR 0021). STATUS counted 90 items
   to verify; the table has 150.

## Consequences

- 518 scripts; 123 in-scope cards with ability text are still unscripted.
- Batches (all with 0 failures):
  - way-of-the-witcher random 10,000 × 2: seed 1 5,235 / 4,499 / 266, seed 2026 5,197 / 4,503 /
    300.
  - Tier 1 vs. random, 1,000 per seat: 988 and 971 wins.
  - Tier 1 mirror, 1,000: 570 / 405 / 25.
- The new cards join the creatable pool, so random creation in other decks draws differently. Seed
  1 random reference numbers that moved: standard 5,726 / 3,919 / 355 → 5,720 / 3,934 / 346; progress
  6,018 / 3,688 / 294 → 6,023 / 3,686 / 291; shupe 5,083 / 4,658 / 259 → 5,088 / 4,652 / 260;
  faction-base 5,296 / 4,412 / 292 → 5,350 / 4,349 / 301; crimson-curse 5,130 / 4,557 / 313 →
  5,126 / 4,560 / 314.
- Unchanged: scripted, starter, keywords, utility, infused, leaders, base-set, and the starter tier 1
  mirror (548 / 433 / 19).

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: way-of-the-witcher random 10,000 × 2 (seeds 1, 2026: 5,235 / 4,499 / 266 and 5,197 / 4,503 / 300), tier 1 vs. random 1,000 per seat (988 and 971 wins), tier 1 mirror 1,000 (570 / 405 / 25)
