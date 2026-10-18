# ADR 0022 — Shupe's Day Off and his adventures (M2 slice 12)

Status: Accepted (M2, 2026-10-04)

## Context

Shupe's Day Off is the Neutral base set's last big gold special: "If your starting deck has no
duplicates, send Shupe on an adventure." Its `related` list in the dump names 18 more cards:

- three adventure specials, Shupe: Mage, Shupe: Hunter and Shupe: Knight (NonOwnable);
- five Shupe unit tokens per adventure, each with one Deploy ability.

The five units of an adventure have the same name as the adventure ("Shupe: Mage"). The script
classes name every card constant after its dump name, and `ScriptRegistryTest` checks that, so 15
cards sharing three names don't fit the usual one constant per card. ADR 0021 left Shupe for a
slice of its own.

## Decision

1. **Package `cards.script.neutral.shupe`.**
   - `ShupeCards` has public constants for the four cards with their own name: `SHUPES_DAY_OFF`,
     `SHUPE_MAGE`, `SHUPE_HUNTER`, `SHUPE_KNIGHT`.
   - The 15 units are package-private constants named after their ability (`MAGE_SPLIT`,
     `HUNTER_ARTIFACT`, `KNIGHT_LOCK`, …).
   - The enum `Adventure` (`MAGE`, `HUNTER`, `KNIGHT`) ties each special to its five units, in the
     dump's `related` order.
   - `ShupeCardsTest` checks the enum against the dump: the Day Off's and each adventure's `related`
     lists, the shared names, Neutral tokens, every unit scripted.
2. **The chain uses existing primitives.**
   - Shupe's Day Off: with no duplicates, `chooseCard` offers the three adventure specials, and
     `createAndPlay` plays the chosen one.
   - The adventure offers its five units the same way. The chosen unit is created and played: it
     asks for its row, then its Deploy runs.
3. **New pieces:**
   - `EffectContext.random(options, count)`: up to `count` distinct picks with the match PRNG
     ("damage 3 random enemy units").
   - `Conditions.noDuplicates(ctx)`: "if your starting deck has no duplicates".
4. **The 15 abilities:**
   - Mage, "transform the rightmost card in each player's hand into a random special": one
     `createRandom` per hand, with the hand card as the memo; the callback transforms it into a
     collectible special.
   - Mage, "split 13 damage between all other units": a continuation that deals 1 damage to a
     random other unit still on the board and queues itself again with the memo counting down. No
     new effect is needed, and each point sees the board after the point before it.
   - Mage, "spawn a random unit on a random row on each side": `createRandom` with the side as
     memo, from the collectible units.
   - Mage, "a random row effect on each row", Hunter, "on an enemy row": any engine row effect,
     3 turns. Hunter's row is chosen.
   - The rest (play a random deck card, 3 random enemies, an enemy artifact, a random enemy, damage
     4, Lock, boost a random hand unit, Resilience, boost an ally by 4) are one-liners.
5. **Demo decks:** `DeckSet.SHUPE` (`ShupeDecks`, `--decks shupe`). These are singleton decks, so
   Shupe always goes on his adventure.
   - Northern Realms "Shupe's Travels": 25 cards, 151 provisions.
   - Nilfgaard "Shupe at Court": 25 cards, 155 provisions.
6. **Interpretations** (rules.md items 111–113, to verify against the client):
   - all three adventures and all five abilities are offered (no random three);
   - "a random row effect" is any engine row effect, boons not being modelled;
   - Shupe excludes himself from his random picks;
   - "the opposite row" is the other row of the unit's own side. *Corrected by ADR 0023:* it is the
     same row on the other side.

## Consequences

- 452 scripts; the Shupe group is done. Shupe's Day Off joins the Create pool (a collectible special).
  The 15 units are tokens and stay out of it.
- Name-sharing token families can follow this pattern: an enum of ids checked against the dump's
  `related` lists, instead of public constants.

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: shupe random 10,000 × 2 (seeds 1, 2026: 5,084 / 4,653 / 263 and 5,109 / 4,655 / 236), tier 1 vs. random 1,000 per seat (974 and 944 wins), tier 1 mirror 1,000 (593 / 382 / 25)
