# ADR 0033 — The Master Mirror and Merchants of Ofir sets (M2 slice 21)

Status: Accepted (M2, 2026-10-05)

## Context

After Thronebreaker (ADR 0032), the largest groups of unscripted in-scope cards were:

- **Master Mirror (6):** Master Mirror, Oneiromancy, Allgod, Amphibious Assault, King Belohun,
  Urcheon of Erlenwald with his Duny.
- **Merchants of Ofir (5):** Radeyah, Matta Hu'uri, Dulla kh'Amanni and Runewright with their Desert
  Treasure, Ofiri Merchant.

All but one fit the engine. Master Mirror repeats its Deploy "whenever you play the rightmost card
from your hand", and a play event doesn't say where in the hand the card was.

## Decision

1. **Engine change:** `GameState.rightmostPlay(player)`.
   - It is the instance the player last played from the right end of their hand, -1 when that play
     took another hand card.
   - `noteHandPlay` sets it before a card leaves the hand: in `Engine.play` and `playSpecial` (the
     turn's card) and in `EffectResolver.playOutsideHand` for plays from the hand by effects.
   - A reaction to the play compares it with the played card. Keyed by instance, it can't confuse
     two plays.
   - Copied and hashed. Golden replay hash `1f1a787c4a1933d8` → `2be2d5a9cad35165`; the match is
     unchanged.
   - Test: `PlayHistoryTest`.
2. **Scope:** 13 scripts.
   - `NeutralMasterMirrorCards`: Master Mirror, Oneiromancy, Allgod.
   - `NeutralMerchantsOfOfirCards`: Radeyah, Matta Hu'uri, Dulla kh'Amanni, Runewright, Ofiri
     Merchant, Desert Treasure.
   - `NorthernRealmsMasterMirrorCards`: Amphibious Assault, King Belohun.
   - `NilfgaardMasterMirrorCards`: Urcheon of Erlenwald, Duny.
3. **Small conventions:**
   - **Urcheon and Duny.** Urcheon's Transform into Duny is no play, so his Order applies Duny's
     "when entering the battlefield" boost itself. Duny's own script boosts when played or Summoned.
   - **Radeyah's stratagems.**
     - "Your faction stratagem" is the leader's faction's Merchants of Ofir stratagem: Engineering
       Solution or Collar.
     - The Neutral ones are the six Merchants of Ofir stratagems. Tactical Advantage is a token.
     - A Spawned stratagem enters the row with its Order, like any spawned card.
4. **Demo decks:** `DeckSet.MIRROR_AND_OFIR` (`MirrorAndOfirDecks`, `--decks mirror-and-ofir`).
   - The decks are singletons, so Radeyah's "no duplicates" holds.
   - Both carry all the Neutral cards of the slice.
   - Northern Realms "Kerack Harbour" adds Amphibious Assault and King Belohun to fourteen cheap
     bronze units.
   - Nilfgaard "Erlenwald Court" adds Urcheon and the cards that give Spying.
5. **Interpretations:** rules.md items 234–244.

## Consequences

- 622 scripts. 18 collectible in-scope cards with ability text and 2 tokens are still unscripted.
  Ronvid the Incessant needs no new primitive; all the others do.
- Batches (all with 0 failures):
  - mirror-and-ofir random 10,000 × 2: seed 1 5,430 / 4,334 / 236, seed 2026 5,362 / 4,417 / 221.
  - Tier 1 vs. random, 1,000 per seat: 996 and 905 wins.
  - Tier 1 mirror, 1,000: 850 / 135 / 15. King Belohun lifts the cheap Northern Realms bronzes to
    6 power.
- Seed 1 random reference numbers that moved because the creatable pool grew:
  - progress 6,016 / 3,695 / 289 → 6,015 / 3,696 / 289
  - shupe 5,077 / 4,664 / 259 → 5,078 / 4,666 / 256
  - way-of-the-witcher 5,294 / 4,429 / 277 → 5,285 / 4,436 / 279
  - price-of-power 4,986 / 4,750 / 264 → 4,981 / 4,756 / 263
  - thronebreaker 5,685 / 4,089 / 226 → 5,690 / 4,079 / 231
- With the new scripts filtered out, all five give their old numbers exactly. So the engine change
  doesn't change play.
- Unchanged: the other sets and the starter tier 1 mirror (548 / 433 / 19).

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: mirror-and-ofir random 10,000 × 2 (seeds 1, 2026: 5,430 / 4,334 / 236 and 5,362 / 4,417 / 221), tier 1 vs. random 1,000 per seat (996 and 905 wins), tier 1 mirror 1,000 (850 / 135 / 15)
