# ADR 0032 — The Thronebreaker set (M2 slice 20)

Status: Accepted (M2, 2026-10-05)

## Context

After Cursed Toad (ADR 0031), Thronebreaker had the most unscripted in-scope cards: 9 (6 Neutral, 2
Nilfgaard, 1 Northern Realms). Most fit the engine. Three did not:

- **Ivo of Belhaven** grows with "every card you played this round". Nothing counted plays.
- **Gascon** reacts to "the second copy of a Bonded unit" you play "this game". The board alone
  can't tell: copies leave it, and Spawned copies aren't plays.
- **Isbel of Hagge** keeps one of the two decks' top cards and gives the other to the opponent.
  Cards could reach their owner's hand, not another player's.

## Decision

1. **Engine changes** (all in `:rules`):
   - **Play history.**
     - `GameState.plays(player)` is the card ids a player played this match, in order.
     - `timesPlayed(player, cardId)` counts one id.
     - `playsThisRound(player)` restarts with each round.
     - `recordPlay` is called wherever a card is played: `EffectResolver.placePlayed` for units and
       artifacts from any zone (created cards included), `playOutsideHand` for specials from outside
       the hand, and `Engine.playSpecial`.
     - Both are copied and hashed. Golden replay hash `0bff2f1b67594f59` → `1f1a787c4a1933d8`; the
       match is unchanged.
   - **Effect `MoveToHand`** (hash tag 62) and `ctx.moveToHand(id, player)`: a deck card to the end
     of `player`'s hand. It becomes theirs (`setOwner`); a full hand keeps nothing.
   - Test: `PlayHistoryTest`.
2. **Scope:** 9 scripts.
   - `NeutralThronebreakerCards`: Gimpy Gerwin, Elf and Onion Soup, Ivo of Belhaven, Gascon, Count
     Caldwell, Strays of Spalla.
   - `NilfgaardThronebreakerCards`: Isbel of Hagge, Traheaern var Vdyffir.
   - `NorthernRealmsThronebreakerCards`: Reynard Odo.
3. **Small conventions:**
   - Elf and Onion Soup keeps the destroyed units' color in its counter for the Create that follows.
   - Count Caldwell remembers the side he started on in a continuation's memo. He changes his Spying
     only when the move really took him across.
   - Strays of Spalla: "Bonded: Boost self by 4 instead" replaces the whole ability.
4. **Demo decks:** `DeckSet.THRONEBREAKER` (`ThronebreakerDecks`, `--decks thronebreaker`).
   - The set's leader abilities: Royal Inspiration and Enslave.
   - Both decks share the six Neutral cards, the set's older Neutral cards and Cutthroats, so that
     Bonded copies reach Gascon.
   - Northern Realms "Lyria's Rebels": Reynard Odo and Black Rayla.
   - Nilfgaard "Hagge's Spies": Isbel and Traheaern.
5. **Interpretations:** rules.md items 225–233.

## Consequences

- 609 scripts. 29 collectible in-scope cards with ability text and 4 tokens are still unscripted.
- Batches (all with 0 failures):
  - thronebreaker random 10,000 × 2: seed 1 5,685 / 4,089 / 226, seed 2026 5,737 / 4,049 / 214.
  - Tier 1 vs. random, 1,000 per seat: 988 and 882 wins.
  - Tier 1 mirror, 1,000: 863 / 131 / 6. Northern Realms wins 86%: Royal Inspiration and Reynard
    Odo boost every turn. The demo decks are for fuzzing, not balance.
- Seed 1 random reference numbers that moved because the creatable pool grew:
  - progress 6,021 / 3,689 / 290 → 6,016 / 3,695 / 289
  - shupe 5,085 / 4,657 / 258 → 5,077 / 4,664 / 259
  - way-of-the-witcher 5,285 / 4,454 / 261 → 5,294 / 4,429 / 277
  - price-of-power 4,989 / 4,746 / 265 → 4,986 / 4,750 / 264
  - cursed-toad 5,218 / 4,468 / 314 → 5,242 / 4,460 / 298
- With the new scripts filtered out, all five give their old numbers exactly. So the engine changes
  don't change play.
- Unchanged: the other sets, including standard and faction-base, and the starter tier 1 mirror
  (548 / 433 / 19).

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: thronebreaker random 10,000 × 2 (seeds 1, 2026: 5,685 / 4,089 / 226 and 5,737 / 4,049 / 214), tier 1 vs. random 1,000 per seat (988 and 882 wins), tier 1 mirror 1,000 (863 / 131 / 6)
