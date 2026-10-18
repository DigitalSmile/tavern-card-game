# ADR 0030 — The Uroboros set (M2 slice 18)

Status: Accepted (M2, 2026-10-05)

## Context

After Price of Power (ADR 0029), Uroboros had the most unscripted in-scope cards: 19, 10 Nilfgaard
(the Baccalà fleet and the var Attre family) and 9 Northern Realms (Redanian intelligence). Every
primitive these cards need already exists, apart from three gaps:

- **A Monsters token.** Sandor de Baccalà spawns a Drone, a Monsters token ("Doomed."), into the
  opponent's deck. No Monsters card had a script, so the Drone would lose its Doomed.
- **Things the engine can't hold:**
  - King Demavend III remembers three Banished cards, more than one counter holds.
  - Henry var Attre creates cards into the opponent's hand and deck.
  - Sigismund Dijkstra reacts to "a boost from other abilities", and reactions don't know a boost's
    source.

## Decision

1. **No engine change.** A new package `cards.script.monsters` (`MonstersTokenCards`) holds the
   Monsters tokens that scripted factions create; for now only the Drone. Monsters decks stay out
   of scope. The coverage report counts no tokens.
2. **Scope:** 17 scripts.
   - `NilfgaardUroborosCards`: Abduction, Sandor de Baccalà, Contaminator, Baccalà, Admiral
     Rompally, The Catriona, Battle Stations!, Imperial Marine, Rosa and Edna var Attre.
   - `NorthernRealmsUroborosCards`: Drakenborg, Redanian Secret Service, Redanian Agent, Ravanen
     Kimbolt, Flotsam, Ship Ballista, Princess Adda.
   - `MonstersTokenCards`: Drone.

   Deferred: Henry var Attre, Sigismund Dijkstra, King Demavend III.
3. **Small conventions:**
   - Counters again carry per-card memory:
     - Imperial Marine: the chosen deck card's instance id + 1.
     - Drakenborg: the Summoned unit's boost.
     - Ravanen Kimbolt and Princess Adda: the turn of their last trigger.
     - Ship Ballista: `turn × 64 + Orders used that turn`.
     - Admiral Rompally: his pick number, to give Lock, Poison and Spying in that order.
   - Battle Stations! counts its plays in the continuation memo.
   - Reactions to an Order resolve before the Order's ability, so Ship Ballista counts its own Order.
     Its test showed this, and it is recorded as an interpretation.
4. **Demo decks:** `DeckSet.UROBOROS` (`UroborosDecks`, `--decks uroboros`).
   - Nilfgaard "Fleet of Baccalà": the nine Nilfgaard cards with Imperial Fleets, Marines and
     Toxicologists.
   - Northern Realms "Redanian Intelligence": the seven Northern Realms cards with Ballistas, Onagers
     and Botchling for Princess Adda.
5. **Interpretations:** rules.md items 185–200, to verify against the client.

## Consequences

- 574 scripts; 68 in-scope cards with ability text are still unscripted.
- Batches (all with 0 failures):
  - uroboros random 10,000 × 2: seed 1 4,809 / 4,966 / 225, seed 2026 4,721 / 5,027 / 252.
  - Tier 1 vs. random, 1,000 per seat: 974 and 991 wins.
  - Tier 1 mirror, 1,000: 358 / 620 / 22 (Nilfgaard 62%).
- Seed 1 random reference numbers that moved with the larger creatable pool:
  - standard 5,718 / 3,942 / 340 → 5,730 / 3,945 / 325
  - progress 6,021 / 3,687 / 292 → 6,027 / 3,689 / 284
  - shupe 5,084 / 4,654 / 262 → 5,077 / 4,663 / 260
  - faction-base 5,342 / 4,363 / 295 → 5,363 / 4,341 / 296
  - crimson-curse 5,117 / 4,570 / 313 → 5,127 / 4,570 / 303
  - way-of-the-witcher 5,256 / 4,466 / 278 → 5,243 / 4,482 / 275
  - price-of-power 4,961 / 4,772 / 267 → 4,966 / 4,767 / 267
- Unchanged: the others, including iron-judgment, and the starter tier 1 mirror (548 / 433 / 19).

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: uroboros random 10,000 × 2 (seeds 1, 2026: 4,809 / 4,966 / 225 and 4,721 / 5,027 / 252), tier 1 vs. random 1,000 per seat (974 and 991 wins), tier 1 mirror 1,000 (358 / 620 / 22)
