# ADR 0018 — Patience, Counters, evolve and Scenarios (M2 slice 8)

Status: Accepted (M2, 2026-10-04)

## Context

After slice 7, 316 in-scope cards (Neutral, Northern Realms, Nilfgaard) were unscripted. By payoff, the next mechanics were Infused, Patience, Counter, evolve and Scenarios. The 14.4.0 dump defines only two of them in its keyword texts:

- **Patience:** "At the end of your turn, if Order is not used, increase the card's specified value by 1 for the rest of the game."
- **Infused:** "Status that adds effects or categories to a card. Removing the status also removes all added effects and categories. Lock disables Infused abilities."

The rules for Counter, evolve and Scenarios come from the card texts.

Infused needs abilities granted to single instances, which is an engine change of its own, and most of its 17 cards are the Cursed Toad Cultist package. Patience, Counter and Scenario chapters all need one thing: a number per card that outlives the card's stay on the board.

## Decision

1. **Scope (decided by me, as the owner delegated content choices):** Patience, Counter, evolve and Scenarios, 25 scripts.
   - *Northern Realms:* the ten Patience mages (Keira Metz, Aretuza Adept, Gerhart of Aelle, Istredd, Ban Ard Student, Leticia Charbonneau, Practice Makes Perfect, Aretuza Student, Alumni, Meditating Mage), Hubert Rejk, Viraxas (Prince, Outcast, King), Siege and Damsel in Distress.
   - *Nilfgaard:* Deithwen Arbalest, the Usurper (Officer, General, Emperor) with the Operative token, and Masquerade Ball.
   - *Neutral:* Alzur, Ragh Nar Roog and Dwimveandra.

   Deferred: Infused (slice 9, with The Eternal Eclipse); Summoning Circle, which must remember a chosen card; Torres var Emreis and Temple of Melitele, which evolve after winning a round.
2. **One counter per card** (`GameState.counter`): an int per instance, 0 when fresh. It is hashed and copied with the state. It is *not* board data: it stays when the card leaves the board ("for the rest of the game") and only a Transform resets it. Patience counts up, a Counter counts removed Counters, a Scenario counts chapters reached. Effect `ChangeCounter` (never below 0), event `CounterChanged`.
3. **Patience** (`CardScript.patience([condition])`) runs in the unit's turn end, after its timer and before its turn-end ability. It applies if the unit is not Locked, still has an Order charge and meets the condition (`Patience (Melee)`). The event `PatienceTriggered` feeds reaction `PATIENCE_TRIGGERED` (Aretuza Adept). Every Patience card has a single-use Order, so "Order not used" means a charge left, as already decided for Kerack City Guard (rules item 50). The bracketed base value is part of each script: Gerhart offers Spells of 4 + counter provisions.
4. **Engine additions:**
   - `ResetOrder`: charges back to the Order's full count, cooldown ended. Used by Viraxas and Dwimveandra's "refresh".
   - `CreateRandom`: one candidate of a creation step drawn with the match PRNG and handed to its callback, with a memo (Alzur: a random unit of the Spell's provision cost).
   - Reaction `GRACE_TRIGGERED` (Damsel in Distress, chapter 1).
5. **Scripts library:**
   - `Scenarios.scenario(progress, prologue, chapter1, chapter2)`: the Prologue is the Deploy. A `UNIT_PLAYED` reaction runs the next chapter when the controller plays a unit that meets `progress`, and destroys the (Doomed) Scenario after the last chapter. Every Scenario of the pool has two chapters, which a test checks against the dump.
   - `Abilities.evolve` / `evolveWithDevotion`: a round-start transform while in hand or deck, from round 2 on.
6. **Interpretations** (rules.md items 69–82, to verify against the client):
   - Patience also grows on the turn the unit was played.
   - Leticia's raise is applied at once, to allies whose Order is unused at that moment. (Superseded by ADR 0035: at the end of the turn; Patience grows when the Order was not used this turn.)
   - Practice Makes Perfect counts the controller's Patience units now on the board, in the graveyard or banished.
   - Keira picks her unique Spells at random.
   - Dwimveandra makes the next progress run the final chapter.
   - Viraxas can't reset his own Order.
   - Evolve skips round 1.
7. **Demo decks:** `DeckSet.PROGRESS` (`ProgressDecks`).
   - Northern Realms "Ban Ard" (Patience mages, Hubert, Viraxas, Siege with its Siege Engines): 26 cards, 157 provisions.
   - Nilfgaard "Masquerade" (Aristocrats, Deithwen, the Usurper; Alzur with Spells, Ragh Nar Roog): 26 cards, 151 provisions.

## Consequences

- 350 scripts; 291 in-scope cards with ability text remain unscripted (45 of them tokens). The most frequent keywords on the unscripted cards are Deploy, Order and Spawn; Infused (17) is the largest missing mechanic.
- The golden replay hash changed (the counter joined the hash); the replayed match is the same.
- The console shows a card's counter as `Counter n`.
- New collectible scripted cards join the pool's Create offers, so decks with Create cards play differently from before this slice (see STATUS for the batch numbers).

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: progress random 10,000 × 2 (seeds 1, 2026: 6,053 / 3,659 / 288 and 6,017 / 3,692 / 291), tier 1 vs. random 1,000 per seat (1,000 and 851 wins), tier 1 mirror 1,000 (880 / 102 / 18)
