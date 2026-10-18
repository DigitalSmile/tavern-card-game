# ADR 0031 — The Cursed Toad set (M2 slice 19)

Status: Accepted (M2, 2026-10-05)

## Context

After Uroboros (ADR 0030), Cursed Toad had the most unscripted in-scope cards by far: 24 collectible
(11 Neutral, 7 Northern Realms, 6 Nilfgaard) and 6 tokens they create. The engine was missing:

- **Boost sources.** Bronwen the Bold infuses "whenever this unit receives a boost from other
  abilities, boost self by the same amount", and Sigismund Dijkstra (Uroboros, deferred in ADR 0030)
  says the same in the deck. `PowerChanged` didn't say who gave the boost. Without that, the
  infused unit's own boost would echo forever.
- **A damage reaction.** Yennefer's Illusion: "When this unit takes damage, destroy self."
- **The turn's damage and boost.** Ornate Censer boosts "by the amount of damage dealt to enemy
  units this turn", or damages "by the amount of boost given to allied units this turn".
- **More Create offers.** Runemage: "For the rest of the game, your Create effects show you 5
  options instead of 3."
- **"Evolve after you win a round"** (Temple of Melitele: Congregation; listed as open since
  ADR 0029).
- **Not reachable without bigger changes:**
  - Prophet locks the units in the opponent's hand, and Torres var Emreis: Founder gives Spying to
    deck cards. Statuses exist only on the board.
  - Founder's "Banish up to 3" is an optional choice.
  - Mysterious Puzzle Box remembers several chosen hand cards.

## Decision

1. **Engine changes** (all in `:rules`):
   - `Event.PowerChanged` gains `source`: the instance whose ability boosted or damaged the card,
     `-1` for Vitality, Bleeding, row effects and the other causes. A 4-argument constructor keeps
     the old call sites.
   - Reaction `BOOSTED_BY_OTHER`: a boost whose source isn't the boosted card. Vitality counts as
     another ability. Like `DECK_CHANGED`, the boosted card hears it even from its hand or deck.
   - Reaction `UNIT_DAMAGED`: a board unit lost power to damage. Armor that absorbs everything, or a
     Shield, doesn't count.
   - `GameState.damageThisTurn(side)` and `boostThisTurn(side)`: damage (armor included) and board
     boosts the units on a side took this turn. The Engine clears them when a turn starts.
   - `GameState.createOffers(player)` (default `DEFAULT_CREATE_OFFERS` = 3):
     - Effect `SetCreateOffers` (hash tag 61) and `ctx.setCreateOffers(n)` change it.
     - `ctx.create` reads it when queued, so Runemage queues its own Create as a continuation.
   - The new state is copied and hashed. Golden replay hash `a075a45b6acc9bf9` →
     `0bff2f1b67594f59`; the match is unchanged.
   - `ScriptTable.heard(reaction)`: whether any script or infusion reacts to it anywhere.
     `EffectResolver.listen` returns early otherwise, so the new reactions cost nothing while
     nobody listens.
   - Tests: `BoostSourceAndTurnTotalsTest`, `ScriptTableTest`, `GameStateTest`, `EffectResolverTest`.
2. **Card-side helpers:**
   - `Conditions.wonLastRound`: a tie counts when the rules give both players the round.
   - `Abilities.evolveAfterWin(into, builder)`: at the start of the next round, like `evolve`.
   - `Conditions.noCardOfTenProvisions`: Ciri: Nova and Golden Nekker share it.
   - `Sources.legendary()`: "a legendary unit" is `Rarity.LEGENDARY`. That is the first rule that
     reads rarity.
   - Infusion `BOLD_ECHO` (18).
3. **Scope:** 26 scripts.
   - `NeutralCursedToadCards`: Aerondight, Arcane Tome, Vial of Forbidden Knowledge and its Unsealed
     form, Ornate Censer, Troll Porter, Runemage, Golden Nekker, Yennefer: Illusionist with
     Yennefer's Illusion, Triss: Meteor Shower.
   - `NorthernRealmsCursedToadCards`: The Maiden's Shield with Bronwen the Bold, Mutagenerator,
     Traveling Priestess, Boholt, Kennet and Gar, Reaver Hunters, Melitele, Temple of Melitele:
     Congregation and Pilgrimage.
   - `NilfgaardCursedToadCards`: Obsidian Mirror, Beauclair, Guillaume de Launfal, Ard Feainn.
   - `NorthernRealmsUroborosCards`: Sigismund Dijkstra.

   Deferred: Mysterious Puzzle Box (and Thing from the Box), Prophet, Torres var Emreis: Founder (and
   Highest Priest).
4. **Small conventions** (each an interpretation in rules.md):
   - **Counters as per-card memory:**
     - Aerondight: its damage.
     - Traveling Priestess: Charges banked in the deck. This is not "charges off the board" in
       general; Combat Engineer still waits.
     - Kennet and Gar: the limit increase.
     - Yennefer: the turn she last struck.
     - Melitele: bonus × 3 + cycle position.
     - Pilgrimage: the shuffled unit's id + 1.
   - "You Spawn" is a Spawn onto your side during your turn (as Princess Adda in ADR 0030).
   - **Reaver Hunters:** the copy enters with 1 less than her current power. A per-instance base
     power would be a new primitive. It isn't worth it for one card in scope (Enraged Cyclops is
     Monsters).
   - **Guillaume de Launfal:** "half of both units' power" is half the sum, for each unit.
   - **Arcane Tome:** "the opposite row" is the row across the board (ADR 0023), so the Tome
     changes hands.
5. **Demo decks:** `DeckSet.CURSED_TOAD` (`CursedToadDecks`, `--decks cursed-toad`).
   - Northern Realms "Melitele's Faithful": the Northern Realms cards with Dijkstra, Soldiers for
     Boholt and Kennet, Redanian Agents to boost deck cards.
   - Nilfgaard "Toussaint Court": the Nilfgaard cards, Knights for Guillaume, Agents and
     Aristocrats for Ard Feainn, and the Neutral cards but the Vial.
   - Both carry the Vial, so the Vials unseal at the start of every match.
   - Golden Nekker sits out: next to these golds its condition never holds.
6. **Interpretations:** rules.md items 201–224.

## Consequences

- 600 scripts. 38 collectible in-scope cards with ability text and 4 tokens are still unscripted
  (68 before).
- Batches (all with 0 failures):
  - cursed-toad random 10,000 × 2: seed 1 5,218 / 4,468 / 314, seed 2026 5,294 / 4,399 / 307.
  - Tier 1 vs. random, 1,000 per seat: 991 and 954 wins.
  - Tier 1 mirror, 1,000: 386 / 593 / 21 (Nilfgaard 59%).
- Seed 1 random reference numbers that moved because the creatable pool grew:
  - standard 5,730 / 3,945 / 325 → 5,764 / 3,902 / 334
  - progress 6,027 / 3,689 / 284 → 6,021 / 3,689 / 290
  - shupe 5,077 / 4,663 / 260 → 5,085 / 4,657 / 258
  - faction-base 5,363 / 4,341 / 296 → 5,289 / 4,403 / 308
  - way-of-the-witcher 5,243 / 4,482 / 275 → 5,285 / 4,454 / 261
  - price-of-power 4,966 / 4,767 / 267 → 4,989 / 4,746 / 265
  - uroboros 4,809 / 4,966 / 225 → 4,721 / 5,032 / 247
- With the new scripts filtered out of the registry, standard, progress, faction-base and uroboros
  give their old numbers exactly. So the engine changes don't change play.
- Unchanged: scripted, starter, keywords, utility, infused, leaders, base set, crimson-curse,
  iron-judgment, and the starter tier 1 mirror (548 / 433 / 19).

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: cursed-toad random 10,000 × 2 (seeds 1, 2026: 5,218 / 4,468 / 314 and 5,294 / 4,399 / 307), tier 1 vs. random 1,000 per seat (991 and 954 wins), tier 1 mirror 1,000 (386 / 593 / 21)
