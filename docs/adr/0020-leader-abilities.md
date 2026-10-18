# ADR 0020 — Leader abilities (M2 slice 10)

Status: Accepted (M2, 2026-10-04)

## Context

Only five leader abilities were scripted (Inspired Zeal, Shieldwall, Imprisonment, Stockpile,
Imperial Formation), all of them plain Orders with charges. Another nine leader abilities in our
three factions, and a group of cards around them, need more from the engine:

- leader abilities that react ("Whenever you boost one or more enemy units during your turn",
  Toussaintois Hospitality; Imposter's Aristocrat boost);
- cards that replace a leader ability (Renfri's curses, Anna Henrietta), give it charges (King
  Radovid V), reset it (Damien de la Tour) or follow its use ("Once all leader Charges are used
  up", "if you used your leader ability this turn", "for each time you used your leader ability
  this game");
- Renfri's blessings, which Infuse the leader ability ("After using your leader ability, …").

The engine kept leader abilities in the command zone as Order holders only: no reactions there,
Transform, `GainCharges`, `ResetOrder` and `ChangeCooldown` fizzled off the board, and nothing
recorded a leader ability's use.

## Decision

1. **Command-zone reactions.** `CardScript.REACTION_ZONES` now includes `Zone.COMMAND`
   (`wheneverIn(Zone.COMMAND, …)`), for card scripts and infusions. The engine visits the zones
   in the list's order (hand, deck, graveyard, command). Only leader abilities react from there;
   no stratagem script registers a command-zone reaction.
2. **A leader ability is a full card.** For the leader instance:
   - Transform replaces it, and it enters anew with the new ability's charges. `GameState.leader(p)`
     still returns the deck's leader, so the deck's faction stays. An unused stratagem in the
     command zone still can't be transformed.
   - `GainCharges`, `ResetOrder` and `ChangeCooldown` work on it. The new
     `ctx.increaseCooldown(target, turns)` raises a cooldown.
   - It can be Infused. Its infusions' turn-end abilities run at the end of its controller's turn,
     after the board's. Its infusions' **Order** abilities run after its own Order has resolved
     ("After using your leader ability"). Board units' infusions get the same Order hook, though
     none uses it yet.
3. **Leader use tracking.** `GameState.leaderUses(p)` (uses this match) and
   `leaderUsedThisTurn(p)` are recorded by `Engine.useLeader` (`recordLeaderUse`). Both are copied
   and hashed. The golden replay hash changed again; the match is the same.
4. **Two small primitives:**
   - `DrawCard` / `ctx.drawCard(id)`: "Draw a card of your choice". A chosen deck card goes to the
     hand like a draw (`CardDrawn`, so `CARD_DRAWN` and `DECK_CHANGED` reactions), unless the hand
     is full.
   - `GainArmor` works on hand and deck cards, like a boost. The armor stays when the card is
     played; shuffling it back resets it.
5. **Script helpers.**
   - `cards.script.common.Leaders`: `onChargesUsedUp`, `baseCharges`, starting deck counts, and
     `nextInstance`/`boostSpawned` for "Spawn … and boost it" (a continuation boosts the new card,
     so `BOOSTED` reactions and Inspired see a real boost).
   - `ctx.leader()`: the controller's leader instance.
6. **Blessings are infusions 11–17** (`Infusions.CHASTITY` … `HUMILITY`, `Infusions.blessing(cardId)`).
   A blessing *card* is scripted too: when it resolves, it Infuses its controller's leader
   ability. Renfri does the same without playing it.
7. **Scope:** 36 scripts.
   - *Leader abilities:*
     - Northern Realms: Mobilization, Royal Inspiration, Pincer Maneuver, Uprising.
     - Nilfgaard: Tactical Decision, Toussaintois Hospitality, Enslave, Double Cross, Imposter.
   - *Renfri:* Renfri, Renfri's Gang, the seven curses (Lust, Gluttony, Greed, Sloth, Envy, Wrath,
     Pride) and the seven blessings (Chastity, Temperance, Charity, Diligence, Kindness, Patience,
     Humility).
   - *Leader cards:*
     - Northern Realms: King Radovid V, Radovid: Judgment.
     - Nilfgaard: Damien de la Tour, Anna Henrietta, Affan Hillergrand, Ducal Guard.
   - *Tokens:* Morvran Voorhis, Lamp Djinn.
   - *Merchants of Ofir stratagems:* Enchanted Armor, Cursed Scroll, Magic Lamp. All seven Neutral
     stratagems are now scripted (Curse of Greed creates one).
8. **Demo decks:** `DeckSet.LEADERS` (`LeaderDecks`).
   - Northern Realms "Royal Court": 25 cards, 142 provisions, no Neutral cards (Devotion).
   - Nilfgaard "Renfri's Court": 28 cards, 27 units, 160 provisions.

   Their leader abilities and stratagems rotate with the match seed (`DeckSet.deck0(long)`;
   `BatchRunner` takes a deck per seed), so one batch plays all nine leader abilities and four
   stratagems.
9. **Interpretations** (rules.md items 91–100, to verify against the client), among them:
   - a curse has a single use, and a fresh curse has its charge even if the replaced ability was spent;
   - Blessing of Chastity checks "not used during this turn";
   - Blessing of Patience gives a used-up leader ability a charge back on an 8-turn Cooldown;
   - Toussaintois Hospitality answers each boosted enemy unit;
   - Morvran Voorhis draws as many as the deck and the hand allow;
   - "different statuses" (Imposter) count every status bit plus Vitality and Bleeding.

## Consequences

- 400 scripts; 241 in-scope cards with ability text remain unscripted.
- Leader abilities can now hold any ability a board card can, except Lock and Zeal, which don't
  apply to them.
- New collectible units (Renfri, Renfri's Gang, the Radovids, Damien, Anna Henrietta, Affan, Ducal
  Guard) join the Create pool, so deck sets with Create effects change their numbers again.
- The console shows a leader ability's Cooldown and blessing (`[Cooldown 8,Infused]`).

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: leaders random 10,000 × 2 (seeds 1, 2026: 5,132 / 4,620 / 248 and 5,245 / 4,523 / 232), tier 1 vs. random 1,000 per seat (980 and 973 wins), tier 1 mirror 1,000 (445 / 537 / 18)
