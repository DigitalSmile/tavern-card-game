# ADR 0028 — The Iron Judgment set (M2 slice 16)

Status: Accepted (M2, 2026-10-05)

## Context

After Way of the Witcher (ADR 0027), Iron Judgment was the set with the most unscripted in-scope
cards: 24. There are 15 Neutral ones, mostly the Iron Falcon Bandits built around Bonded, 6
Nilfgaard ones (Ard Feainn, Ramon, War Council, Ffion) and 3 Northern Realms ones (Shani,
Trollololo, Donimir). Most fit existing primitives, with three gaps:

- **Defender.** Ffion and Donimir carry it; the client defines it as a "status that prevents the
  opponent from targeting other cards in this row".
- **"Replay"** (One-Eyed Betsy) had no primitive.
- **"A Bonded unit"** had no shared test; Bonded itself was only `Conditions.bonded`, "you control a
  copy of this card".

## Decision

1. **New engine piece: `Status.DEFENDER`** (appended; the ordinal is part of the state hash).
   - A board unit on the chooser's opponent's side is not an option of a choice while another card
     on its row has Defender. The filter sits where Immunity filters options.
   - The Defender itself stays a valid target, and so do random picks, row-wide effects and the
     Defender's own player's choices.
   - Test: `DefenderTest`.
2. **New script helpers:**
   - `Targets.bondedUnit`: a unit whose card has the `bonded` keyword. As with Adrenaline in ADR
     0027, cards that only mention Bonded count too; the dump tags them alike.
   - `Abilities.replay`: `returnToHand` then `playFromHand`, so the unit comes back reset and is not
     the turn's card.
3. **Scope:** 21 scripts.
   - `NeutralIronJudgmentCards`: Geralt: Axii, Iris: Shade, One-Eyed Betsy, Vlodimir von Everec,
     Free Company, Surrender, Iron Falcon Knife Juggler, Iron Falcon Troubadour, Wagon, Sapper,
     Highwaymen, Armorer's Workshop.
   - `NilfgaardIronJudgmentCards`: Ramon Tyrconnel, War Council, Ffion var Gaernel, Ard Feainn
     Crossbowman, Light Cavalry and Heavy Cavalry.
   - `NorthernRealmsIronJudgmentCards`: Shani, Trollololo, Donimir of Troy.

   Deferred:
   - Knickers ("This unit may raid the battlefield to aid you in battle"): the text names no
     mechanic to implement.
   - Olgierd: Immortal ("power cannot be changed by other abilities") and Living Armor ("power is
     always equal to its Armor"). Both need a continuous power rule in the resolver (damage, boosts,
     set and reset by other cards), not a script.
4. **Small conventions:**
   - Counters again carry per-card memory:
     - Wagon: the Banished card id.
     - Ard Feainn Crossbowman: the turn of your last Soldier play.
     - Light Cavalry: the instance id + 1 of the last enemy unit played while it was on the board.
   - Ramon arms his copy in a continuation, with the copy's instance id (the next free one) as memo.
   - Heavy Cavalry checks "reaches 5 Armor" in a continuation after its armor gain.
5. **Demo decks:** `DeckSet.IRON_JUDGMENT` (`IronJudgmentDecks`, `--decks iron-judgment`).
   - Northern Realms "Iron Falcons": Shani, Trollololo and Donimir with the Bandit pairs, Wagons,
     Sappers with Dimeritium Bombs and Armorer's Workshops.
   - Nilfgaard "Ard Feainn": Ramon, War Council and Ffion with the Ard Feainn pairs, Alba Pikemen and
     Battle Preparations, plus Geralt: Axii with Eskel, Vesemir and Lambert.
6. **Interpretations:** rules.md items 151–167, to verify against the client.

## Consequences

- 539 scripts; 102 in-scope cards with ability text are still unscripted.
- Batches (all with 0 failures):
  - iron-judgment random 10,000 × 2: seed 1 4,767 / 4,999 / 234, seed 2026 4,846 / 4,892 / 262.
  - Tier 1 vs. random, 1,000 per seat: 991 and 993 wins.
  - Tier 1 mirror, 1,000: 633 / 335 / 32. Northern Realms leans, as the scripted decks do (61%).
    The demo decks only have to exercise the cards, so the lean was not analysed.
- Seed 1 random reference numbers that moved with the larger creatable pool:
  - standard 5,720 / 3,934 / 346 → 5,697 / 3,942 / 361
  - progress 6,023 / 3,686 / 291 → 6,036 / 3,679 / 285
  - shupe 5,088 / 4,652 / 260 → 5,093 / 4,647 / 260
  - crimson-curse 5,126 / 4,560 / 314 → 5,140 / 4,546 / 314
  - way-of-the-witcher 5,235 / 4,499 / 266 → 5,290 / 4,438 / 272
- Unchanged: the others, and the starter tier 1 mirror (548 / 433 / 19).

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: iron-judgment random 10,000 × 2 (seeds 1, 2026: 4,767 / 4,999 / 234 and 4,846 / 4,892 / 262), tier 1 vs. random 1,000 per seat (991 and 993 wins), tier 1 mirror 1,000 (633 / 335 / 32)
