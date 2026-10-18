# ADR 0034 — The last in-scope cards (M2 slice 22)

Status: Accepted (M2, 2026-10-05)

## Context

After the Master Mirror and Merchants of Ofir sets (ADR 0033), 18 collectible in-scope cards and 2
tokens were unscripted. No set group was left: almost every card needed a primitive of its own.

- **Charges for cards off the board:** Combat Engineer. Traveling Priestess (ADR 0031) only faked
  it with her counter.
- **"Targeted by" a card:** Ale of the Ancestors.
- **Optional and yes/no questions:** Cintrian Envoy, Maxii van Dekkar, Torres var Emreis: Founder's
  "up to 3".
- **Remembered cards:** Summoning Circle, King Demavend III, Mysterious Puzzle Box.
- **Power rules:** Olgierd: Immortal, Living Armor.
- **Moves into the other player's graveyard or out of it:** Vypper, Vilgefortz: Renegade.
- **Game history:**
  - Artaud Terranova needs the units you gave Spying.
  - Tissaia de Vries needs the Orders used this turn.
- **Create into the other hand, with "the rest":** Henry var Attre.
- **Statuses on hand and deck cards:** Prophet's Lock, Torres's Spying.
- **No new primitive:** Ronvid the Incessant, and Knickers, whose text names no mechanic.

## Decision

1. **Engine changes**, each tested in `LastCardsMechanicsTest`:
   - **Banked charges.** `GainCharges` on a hand or deck card with a charged Order adds to
     `GameState.bankedCharges` (`ChargesChanged`). `enterBoard` adds them to the Order's charges.
     Traveling Priestess now uses this instead of her counter.
   - **Targeted.** Reaction `TARGETED` follows each answered target question. Subject: the chosen
     card; amount: the instance that asked. The `Engine` queues it before the answer resolves.
   - **Questions.**
     - `Choose.optional` adds `PendingChoice.DECLINE` (-1), which picks nothing and ends the question
       (`ctx.chooseOptional`, `ctx.chooseUpToOptional`).
     - A yes/no question uses `ChoiceKind.OPTION`, effect `Ask`, `ctx.ask`, event `OptionRequested`,
       options `EffectContext.YES_NO`.
     - The console shows "None", "Yes" and "No".
   - **Deck shuffle.** Effect `ShuffleDeck`, event `DeckShuffled`.
   - **Remembered cards.** `GameState.remembered(id)` is a list of instance ids per card
     (`Remember`, `Forget`, `MemoryChanged`), kept wherever the card goes.
   - **Power rules.**
     - `CardScript.fixedPower`: boosts, power damage, set and healed power from other cards or from
       nobody are ignored. Armor still takes damage.
     - `CardScript.powerIsArmor`: power follows the armor after every change and on entering the
       board; at 0 the unit is destroyed.
   - **Ownership moves.**
     - `SendToGraveyard` moves a board, hand or deck card to either graveyard; from the board there is
       no Deathwish.
     - `MoveToHand` also takes graveyard cards.
     - `ctx.summonFrom(id, from, player, row)` Summons onto either side.
   - **Histories.**
     - `GameState.spiedBy(player)` lists the units a player's abilities gave Spying.
     - `GameState.ordersThisTurn()` lists the cards whose Order was used this turn.
     - Both are read as sets and hashed sorted.
   - **Create offers.** `ctx.offers()` in a Create's callback; `ctx.createInHand(cardId, player)`.
   - **Statuses off the board.**
     - `GiveStatus` on a hand or deck card stores the status in `GameState.pendingStatuses`
       (`PendingStatusChanged`, no reactions); the card gains it when it enters the board.
     - A unit that enters Locked runs no Deploy and no Summon ability.
     - A Lock waiting in the hand ends with the round.
     - `RemoveStatus` clears a waiting status.
   - **Transformed sources.** A queued question, Create or continuation whose card has transformed
     meanwhile now fizzles. Before, the engine threw "has no step". The batch found this: the Highest
     Priest played a Cursed Knight, which transformed the Priest.
   - **Hash.** The new state is hashed, and `Choose` hashes its optional flag. Golden replay hash
     `2be2d5a9cad35165` → `92c69990d3de1ae5`; the match is unchanged.
2. **Scope:** 20 scripts, each added to its set's class (a `lastCards()` list appended to `all()`).
   - `NilfgaardBaseSetCards`: Combat Engineer.
   - `NeutralBaseSetCards`: Summoning Circle, Ale of the Ancestors (infusion `ANCESTRAL_ALE`, 19).
   - `NorthernRealmsBaseSetCards`: Ronvid the Incessant.
   - `NorthernRealmsCrimsonCurseCards`: Cintrian Envoy.
   - `NeutralIronJudgmentCards`: Knickers, Olgierd: Immortal, Living Armor.
   - `NeutralWayOfTheWitcherCards`: Maxii van Dekkar.
   - `NilfgaardWayOfTheWitcherCards`: Vypper.
   - `NilfgaardPriceOfPowerCards`: Artaud Terranova, Vilgefortz: Renegade.
   - `NorthernRealmsPriceOfPowerCards`: Tissaia de Vries.
   - `NeutralCursedToadCards`: Mysterious Puzzle Box, Thing from the Box.
   - `NilfgaardCursedToadCards`: Prophet, Torres var Emreis: Founder, Torres var Emreis: Highest
     Priest.
   - `NorthernRealmsUroborosCards`: King Demavend III.
   - `NilfgaardUroborosCards`: Henry var Attre.

   Every Neutral, Northern Realms and Nilfgaard card now has a script (243, 168, 168).
3. **Demo decks:** `DeckSet.LAST_CARDS` (`LastCardsDecks`, `--decks last-cards`).
   - Northern Realms "Last Stand": its new cards and every Neutral card of the slice.
   - Nilfgaard "Torres's Conclave": its new cards with Machines and Spying cards.
4. **Interpretations:** rules.md items 245–264. Item 214 now refers to the banked charges.

## Consequences

- 642 scripts. The coverage gate passes for the whole Neutral, Northern Realms and Nilfgaard pool.
- Batches (all with 0 failures):
  - last-cards random 10,000 × 2: seed 1 4,609 / 5,183 / 208, seed 2026 4,630 / 5,121 / 249.
  - Tier 1 vs. random, 1,000 per seat: 977 and 982 wins.
  - Tier 1 mirror, 1,000: 656 / 328 / 16.
  - Starter tier 1 mirror, 10,000 (seed 2026): 0 failures.
- Seed 1 random reference numbers that moved because the creatable pool grew:
  - standard 5,764 / 3,902 / 334 → 5,688 / 3,966 / 346
  - progress 6,015 / 3,696 / 289 → 6,016 / 3,695 / 289
  - shupe 5,078 / 4,666 / 256 → 5,083 / 4,660 / 257
  - faction-base 5,289 / 4,403 / 308 → 5,327 / 4,372 / 301
  - crimson-curse 5,127 / 4,570 / 303 → 5,114 / 4,579 / 307
  - way-of-the-witcher 5,285 / 4,436 / 279 → 5,289 / 4,438 / 273
  - price-of-power 4,981 / 4,756 / 263 → 4,984 / 4,739 / 277
  - uroboros 4,721 / 5,032 / 247 → 4,687 / 5,075 / 238
  - cursed-toad 5,242 / 4,460 / 298 → 5,249 / 4,442 / 309
  - thronebreaker 5,690 / 4,079 / 231 → 5,686 / 4,081 / 233
  - mirror-and-ofir 5,430 / 4,334 / 236 → 5,356 / 4,405 / 239
- With the new scripts filtered out, all eleven give their old numbers exactly.
- **Tier 1 mirrors:** starter (1,000) 548 / 433 / 19 → 549 / 432 / 19, scripted (10,000)
  6,095 / 3,603 / 302 → 6,094 / 3,604 / 302. The Order history joined the search
  key, so positions that differ only in which Orders were used are now different positions: the
  rules can tell them apart (Tissaia). Without the new fields in the hash the starter mirror gives
  548 / 433 / 19; random play is unchanged.

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: last-cards random 10,000 × 2 (seeds 1, 2026: 4,609 / 5,183 / 208 and 4,630 / 5,121 / 249), tier 1 vs. random 1,000 per seat (977 and 982 wins), tier 1 mirror 1,000 (656 / 328 / 16); starter tier 1 mirror 10,000 (seed 2026) without failures
