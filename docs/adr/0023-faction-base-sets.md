# ADR 0023 — The Northern Realms and Nilfgaard base sets (M2 slice 13)

Status: Accepted (M2, 2026-10-04)

## Context

After the Neutral base set (ADR 0021) and Shupe (ADR 0022), the factions' own base set cards were
the next coherent group: 30 unscripted base set cards of Northern Realms and Nilfgaard, plus the
tokens they make. Most need only existing primitives. A few need more:

- False Ciri, Master of Puppets and others "move to the opposite row": in the card texts that is
  the row across the board (Ocvist's Cataclysm already used it so). It is a move to the other side
  that keeps Spying as it is, unlike Seize. ADR 0022's Shupe: Mage read it as the other row of the
  unit's own side, which was wrong.
- Yennefer's Invocation and Infiltrator move a card into the *other* player's deck.
- Infiltrator acts "at the end of the round".
- Priscilla heals "by 4", not completely.
- Spotter "loses all Armor".

## Decision

1. **New engine pieces:**
   - `MoveAcross` / `ctx.moveAcross(id)`: the same row on the other side, every status kept; it
     fizzles on a full row.
   - `MoveToDeck` / `ctx.moveToDeck(id, player, at)`: into `player`'s deck at the top, the bottom
     or a random position. The card becomes `player`'s (`GameState.setOwner`; the owner is
     already hashed). The deck events (`CardPutInDeck`, `ShuffledIntoDeck`) name the new owner.
   - `Heal` takes an amount; `Heal.FULL` keeps the old full heal and its old hash.
     `ctx.heal(id, amount)`.
   - `LoseArmor` / `ctx.loseArmor(id, amount)`: not damage, so no Exposed.
   - Trigger `ROUND_END` (`CardScript.Builder.roundEnd`, appended to the enum and the record).
     - It fires for board cards that are not Locked, the round starter's side first.
     - It runs after the round's scores are recorded and before the board is cleared, so a unit
       can leave the board before it would go to the graveyard.
     - Like the start-of-game and start-of-round abilities, it may not ask for a choice.
   - `Targets.topUnits(ctx, player, n)` and `Targets.randomRow(ctx)`; Shupe uses the latter now.
2. **Scope:** 28 scripts.
   - `cards.script.northern.NorthernRealmsBaseSetCards` (10): Ban Ard Tutor, Bloody Flail, Draug,
     King Foltest, Mad Kiyan, Princess Pavetta, Priscilla, Roche: Merciless, Sabrina's Inferno,
     Vandergrift's Blade.
   - `cards.script.nilfgaard.NilfgaardBaseSetCards` (18): Alba Spearman, Infiltrator, Nauzicaa
     Brigade, Slave Driver, Spotter, Ardal aep Dahy, Assire var Anahid, Cantarella, Cynthia with
     The Guardian, Emhyr var Emreis, False Ciri, Fringilla Vigo, Letho of Gulet, Stefan Skellen
     with Ace up the Sleeve, Vilgefortz, Yennefer's Invocation.

   Deferred:
   - Combat Engineer: it gives charges to Machines in the hand and deck, and the engine keeps
     charges only for cards on the board.
   - Jan Calveit: he "moves up in the deck at the start of the game", which needs a start-of-game
     step after the shuffle. It goes with the other start-placement cards: Musicians of Blaviken,
     Ring of Favor, Sunset Wanderers.
3. **Shupe: Mage fixed:** it moves its random unit with `moveAcross` (rules.md item 113).
4. **Demo decks:** `DeckSet.FACTION_BASE` (`FactionBaseSetDecks`, `--decks faction-base`).
   - Northern Realms "Kaedwen Court".
   - Nilfgaard "Imperial Intrigue", with four Tactics, so Stefan Skellen plays one Ace.
5. **Interpretations** (rules.md items 114–123, to verify against the client):
   - the opposite row;
   - a card in another player's deck changes owner;
   - the round-end timing;
   - Ban Ard Tutor's "unique";
   - Sabrina's "if any were destroyed";
   - King Foltest's "first time each turn";
   - Spotter's Order;
   - Priscilla's cooldown reset;
   - Slave Driver's played copy;
   - Emhyr's once-per-turn refresh.

## Consequences

- 480 scripts.
- A card can now change owner during a match.
- Round-end abilities exist for Archgriffin and Vypper. Archgriffin also needs to keep its boost
  in the deck, so it is not done yet.
- The Shupe batch numbers changed with the Shupe: Mage fix.

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: faction-base random 10,000 × 2 (seeds 1, 2026: 5,296 / 4,412 / 292 and 5,306 / 4,391 / 303), tier 1 vs. random 1,000 per seat (986 and 945 wins), tier 1 mirror 1,000 (422 / 543 / 35)
