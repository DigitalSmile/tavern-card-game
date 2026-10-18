# ADR 0029 — The Price of Power set (M2 slice 17)

Status: Accepted (M2, 2026-10-05)

## Context

After Iron Judgment (ADR 0028), Price of Power had the most unscripted in-scope cards that the
engine could mostly carry: 20. There are 5 Neutral ones, 11 Nilfgaard ones (the Thanedd coup mages
and agents) and 4 Northern Realms ones (the Chapter of Wizards). Gaps:

- **Rience** "moves 1 to your graveyard" from the deck. Only hand cards could go there (`Discard`).
- **Bearification** transforms artifacts into **Elder Bear**, an unscripted "No ability" card, so it
  was not in the implemented pool.
- **Game history** that a card's counter cannot hold:
  - Artaud Terranova needs every unit you gave Spying during the game.
  - Tissaia de Vries needs the Mages that used their Order this turn.
- **Vilgefortz: Renegade** swaps a hand card with one from the opponent's graveyard: a card moving
  into the other player's graveyard, the same gap as Vypper's (ADR 0027).

## Decision

1. **Engine change:** `Discard` also takes deck cards ("move it to your graveyard").
   - `ctx.moveToGraveyard(id)` queues it.
   - The event is the same `CardMoved`, which from a deck fires `DECK_CHANGED`.
   - No new effect type, so no new hash tag.
   - Test: `BaseSetMechanicsTest`.
2. **Scope:** 18 scripts.
   - `NeutralPriceOfPowerCards`: Teleportation, Megascope, Bearification, The Mushy Truffle, Alissa
     Henson, plus Elder Bear as a script without ability (like Chort; listed as passive in
     `ScriptRegistryTest`).
   - `NilfgaardPriceOfPowerCards`: Rience, Dead Man's Tongue, Blightmaker, Mage Assassin, Master of
     Puppets, Thanedd Turncoat, Lydia van Bredevoort, Imperial Practitioner, Illusionist.
   - `NorthernRealmsPriceOfPowerCards`: Casting Contest, Chapter of Wizards, Raffard's Vengeance.

   Deferred: Artaud Terranova, Tissaia de Vries (game history), Vilgefortz: Renegade (a card into the
   opponent's graveyard).
3. **Small conventions:**
   - Megascope and Chapter of Wizards keep a card id in their counter (the chosen unit, the last
     bronze Mage played since the Chapter arrived).
   - Dead Man's Tongue carries the running cost sum in the choice memo.
   - Raffard's Vengeance has its own Crew test, with Mages counting as Soldiers.
4. **Demo decks:** `DeckSet.PRICE_OF_POWER` (`PriceOfPowerDecks`, `--decks price-of-power`).
   - Northern Realms "Chapter of Wizards": Chapter, Raffard, Casting Contests and the five Neutral
     cards, with unit pairs for Raffard's Crew.
   - Nilfgaard "Thanedd Coup": the nine Nilfgaard cards, six of them in pairs.
   - The first Northern Realms list had 14 units and 11 artifacts and specials. It won only 43% of
     random matches (seed 1: 4,342 / 5,368 / 290) and 16% in the tier 1 mirror, so it was rebuilt
     around 17 units.
5. **Interpretations:** rules.md items 168–184, to verify against the client.

## Consequences

- 557 scripts; 84 in-scope cards with ability text are still unscripted.
- Batches (all with 0 failures), after the rebuild:
  - price-of-power random 10,000 × 2: seed 1 4,961 / 4,772 / 267, seed 2026 4,919 / 4,819 / 262.
  - Tier 1 vs. random, 1,000 per seat: 978 and 989 wins.
  - Tier 1 mirror, 1,000: 182 / 799 / 19. Nilfgaard leans strongly in the mirror.
- The lean was checked for a broken script before the decks were kept. In 200-match tier 1 mirrors,
  replacing any one of the nine new Nilfgaard cards (or pairs) with Iron Falcon Infantry left Northern
  Realms at 15–31% (base 16%); Rience counts most. No card stands out, and nothing failed, so it is
  the deck's strength under the tier 1 search. The demo decks only have to exercise the cards.
- Seed 1 random reference numbers that moved with the larger creatable pool:
  - standard 5,697 / 3,942 / 361 → 5,718 / 3,942 / 340
  - progress 6,036 / 3,679 / 285 → 6,021 / 3,687 / 292
  - shupe 5,093 / 4,647 / 260 → 5,084 / 4,654 / 262
  - faction-base 5,350 / 4,349 / 301 → 5,342 / 4,363 / 295
  - crimson-curse 5,140 / 4,546 / 314 → 5,117 / 4,570 / 313
  - way-of-the-witcher 5,290 / 4,438 / 272 → 5,256 / 4,466 / 278
- Unchanged: the others, including iron-judgment, and the starter tier 1 mirror (548 / 433 / 19).

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: price-of-power random 10,000 × 2 (seeds 1, 2026: 4,961 / 4,772 / 267 and 4,919 / 4,819 / 262), tier 1 vs. random 1,000 per seat (978 and 989 wins), tier 1 mirror 1,000 (182 / 799 / 19)
