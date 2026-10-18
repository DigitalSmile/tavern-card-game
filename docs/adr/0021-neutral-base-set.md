# ADR 0021 — The Neutral base set (M2 slice 11)

Status: Accepted (M2, 2026-10-04)

## Context

The base set's Neutral golds and specials are the cards a collection and the first opponents (M7,
M8) will show most: Ciri, Geralt: Igni, Regis, the Trisses, the Dragons, the Constructs, Roach,
Commander's Horn, Decoy and others. About thirty of them were still unscripted. Most need only
existing primitives, but a few need more:

- Ciri and Sihil "move back to your hand";
- Iris' Companions Discards;
- Iris von Everec acts "at the end of your turn, if this card is in your graveyard";
- Saesenthessis: Blaze reacts to enemy units being destroyed or Banished;
- Vaedermakar and Scepter of Storms change row-effect durations;
- Ihuarraquax makes *each* player summon;
- Sihil transforms after it has gone to the graveyard.

## Decision

1. **New engine pieces:**
   - `ReturnToHand` / `ctx.returnToHand(id)`: from the board (reset like leaving it), a graveyard or a
     deck to the owner's hand; fizzles on a full hand.
   - `Discard` / `ctx.discard(id)`: a hand card goes to its owner's graveyard, or is banished when Doomed.
   - `ChangeRowEffectTurns` / `ctx.changeRowEffect(rowCode, delta)` (event `RowEffectChanged`): at 0
     the effect ends.
   - `ctx.summonFor(id, player, row)`: a summon onto another player's side, for "each player Summons".
   - Reactions `TURN_ENDED`, `UNIT_DESTROYED` and `UNIT_BANISHED`, appended to `Reaction`:
     - `TURN_ENDED` comes from an internal `TurnEnding` event, which is not in an action's events, so
       event logs are unchanged. Its reactions resolve before the board's turn-end effects.
     - `UNIT_BANISHED` comes from the new `CardBanished` event of an effect's Banish. A Doomed unit
       that is destroyed counts as destroyed only.
   - Transform works on graveyard cards. Banished cards and an unused stratagem still can't transform.
2. **Helpers:**
   - `Abilities.lineage(builder)` and `Abilities.lineage(ctx)`: `Lineage`, "at the start of the game,
     boost self by the number of Dragons in your starting deck", the card itself included.
   - `Conditions.lostLastRound(ctx)`: "when you lose a round"; a tie is no loss.
3. **Scope:** 33 scripts in `cards.script.neutral.NeutralBaseSetCards`.
   - Ciri, Geralt: Igni, Regis, Regis: Higher Vampire, Eskel: Pathfinder.
   - Triss Merigold, Triss: Butterflies, Yennefer: Divination, Stregobor, Vaedermakar, Operator.
   - Villentretenmerth, Myrgtabrakke, Ocvist, Saesenthessis: Blaze.
   - Colossal Ifrit, Primordial D'ao, Enraged Ifrit, Frenzied D'ao.
   - Roach, Iris von Everec, Iris' Companions, Ihuarraquax, Angoulême, Doppler.
   - Decoy, Commander's Horn, Bekker's Dark Mirror, Wyvern Scale Shield, Sihil, Masterful Sihil,
     Black Blood, Scepter of Storms.

   Deferred:
   - Summoning Circle (a remembered target card);
   - the Shupe cards (their own slice);
   - Elder Bear (a vanilla token, Bearification's).
4. **Sihil's loop.** As first written, Masterful Sihil always went back to the hand. Once the opponent
   had passed, a player could replay it every turn. The tier 1 AI never passed, and a match ran into
   the 10,000-action cap: ten tier 1 matches took over ten minutes. Now Sihil's Deathblow and
   Masterful Sihil return the card only after a bronze card was actually played ("then" stops when
   the part before it did nothing). Each return costs a hand card, so the loop ends; the ten matches
   take 4 seconds.
5. **Demo decks:** `DeckSet.BASE_SET` (`BaseSetDecks`, `--decks base-set`).
   - Northern Realms "Witcher's Contract": 25 cards, 161 provisions.
   - Nilfgaard "Dragons and Constructs": 25 cards, 165 provisions; Lineage 4.
6. **Interpretations** (rules.md items 101–110, to verify against the client), among them:
   - Ciri returns from the graveyard at the start of the next round;
   - Regis repeats until a pass destroys nothing;
   - "Constructs you played this game" counts the controller's other Constructs on the board, in the
     graveyard or banished;
   - Commander's Horn centres on an allied unit;
   - Eskel's "primary category not in your starting deck" means no starting deck card has that
     category.

## Consequences

- 433 scripts; 208 in-scope cards with ability text remain unscripted.
- The new collectible units join the Create pool, so deck sets with Create effects change their
  numbers again.
- A "move back to your hand" card may only loop when each loop costs a card.

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: base set random 10,000 × 2 (seeds 1, 2026: 4,464 / 5,263 / 273 and 4,419 / 5,309 / 272), tier 1 vs. random 1,000 per seat (954 and 973 wins), tier 1 mirror 1,000 (385 / 598 / 17)
