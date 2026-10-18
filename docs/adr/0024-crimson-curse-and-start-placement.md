# ADR 0024 — The Crimson Curse set and start placement (M2 slice 14)

Status: Accepted (M2, 2026-10-04)

## Context

ADR 0023 deferred Jan Calveit: he "moves up in the deck at the start of the game", which only
makes sense after the shuffle, and the engine's game-start abilities run before it. Three more
cards decide where they start:

- Musicians of Blaviken start on the Ranged row.
- Ring of Favor starts in the hand.
- Sunset Wanderers start in the leftmost position of the hand.

The Crimson Curse expansion had 17 unscripted cards across the three factions. Together with these
four (Musicians are themselves Crimson Curse) they make a group of about twenty.

## Decision

1. **New engine pieces:**
   - Trigger `START_PLACEMENT` (`CardScript.Builder.startPlacement`, appended to the enum and the
     record).
     - It fires for starting deck cards after both decks are shuffled, before the coin flip and the
       opening draws, player 0 first.
     - It may not ask for a choice.
     - "Starts in your hand" puts the card on top of the deck, so the opening draw takes it, and it
       is the leftmost card if it was placed last.
   - `MoveInDeck` / `ctx.moveInDeck(id, delta)` (towards the top) and `MoveInHand` /
     `ctx.moveInHand(id, delta)` (to the right), stopping at the ends; event `CardMoved` within the
     zone.
   - `SortDeck` / `ctx.sortDeck(player)`, event `DeckSorted`: the highest provision cost on top,
     ties keep their order.
   - Reaction `TURN_STARTED`, from the `TurnStarted` event. It runs before the board's turn-start
     abilities, so hand cards can react.
   - `ctx.repeatDeploy(id)`: a `Fire` of another unit's Deploy for the ability's controller.
   - A deck card now sees its own `DECK_CHANGED` ("When moved to the deck"). It is the only
     reaction where a card in a zone sees an event about itself.
   - `Abilities.grace(n)`: the availability of an `Order (Grace n)`.
2. **Scope:** 19 scripts.
   - `NeutralCrimsonCurseCards`: Spring Equinox, Hen Gaidth Sword, Lady of the Lake, Land of a
     Thousand Fables, Musicians of Blaviken, Regis: Bloodlust, Syanna, Tesham Mutna Sword,
     Vivienne: Oriole, Ring of Favor.
   - `NilfgaardCrimsonCurseCards`: Duchess' Informant, Milton de Peyrac-Peyran, Palmerin de
     Launfal, Roderick of Dun Tynne, Tourney Shaelmaar.
   - `NorthernRealmsCrimsonCurseCards`: Queen Adalia, Windhalm of Attre.
   - Sunset Wanderers is added to `NeutralBaseSetCards`, and Jan Calveit to `NilfgaardBaseSetCards`.

   Deferred: Cintrian Envoy ("You may move 1 to the top"), until optional choices exist.
3. **Small conventions:**
   - Hen Gaidth Sword keeps the stored soul's card id in the counter.
   - Milton keeps the round above the last boost in the counter.
   - Roderick packs his two random cards into the choice memo.
4. **A test fix:** Alzur's Thunder's test asserted on the size of the melee row, which depends on
   which random unit is spawned. Each slice that adds collectible units changes that pick. It now
   checks that nothing is spawned.
5. **Demo decks:** `DeckSet.CRIMSON_CURSE` (`CrimsonCurseDecks`, `--decks crimson-curse`).
   - Northern Realms "Blood and Wine": Ring of Favor, Sunset Wanderers, Syanna with Vivienne, and
     Spring Equinoxes with Biting Frosts.
   - Nilfgaard "Toussaint Court": Milton with Palmerin, Jan Calveit, Roderick. Musicians of
     Blaviken start on the Ranged row, because no other card in the deck costs 4.
6. **Interpretations** (rules.md items 124–136, to verify against the client).

## Consequences

- 499 scripts.
- A card can now act between the shuffle and the coin flip.
- Mulligans are still not "moves to the deck" (item 87), so a mulliganed Ring of Favor stays in
  the deck.

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: crimson-curse random 10,000 × 2 (seeds 1, 2026: 5,130 / 4,557 / 313 and 5,110 / 4,606 / 284), tier 1 vs. random 1,000 per seat (993 and 972 wins), tier 1 mirror 1,000 (540 / 437 / 23)
