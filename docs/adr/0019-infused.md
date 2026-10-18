# ADR 0019 — Infused (M2 slice 9)

Status: Accepted (M2, 2026-10-04)

## Context

The 14.4.0 dump defines Infused as: "Status that adds effects or categories to a card. Removing the status also removes all added effects and categories. Lock disables Infused abilities." Seventeen unscripted cards in our three factions use the keyword. They grant per-instance abilities ("Infuse an enemy unit with 'Whenever this unit receives a boost, damage self by 1'") or categories ("Infuse it with the Witcher category"), sometimes to cards in the hand or deck (The Eternal Eclipse, Master of Ceremonies, Eternal Eclipse Deacon).

Until now a card's abilities came only from its card id's script, and its categories only from its definition.

## Decision

1. **Infusions are numbered scripts.** `CardScripts.infusions()` maps an infusion id (0–31) to a `CardScript`. `:cards` defines them in `cards.script.infusion.Infusions`, in the same append-only way as the reaction ordinals. A card's infused abilities are a 32-bit mask (`GameState.infusions`). An infused ability runs with the infused card as `ctx.self()` and its controller as `ctx.side()`, so "your" in the quoted text is the infused card's controller. Supported:
   - reactions on the board, and from the hand or deck when the infusion says so;
   - turn-end abilities;
   - Deathwish, fired after the card left the board;
   - abilities after the card is played or summoned.

   Infusions ask no questions, so effects `FireInfusion` and `ReactInfusion` don't need choice routing.
2. **Added categories** are interned per match (`GameState` keeps the names, up to 32, and a mask per card). `GameState.hasCategory(id, name)` counts them, and every script's instance category check now goes through it (31 call sites). Category checks on bare definitions (`Sources`, Create candidates) stay definition-based.
3. **Lifetime.** Infused abilities and categories go with a card between the hand, the deck and the board. They are lost when the card leaves the board, is shuffled or put into a deck from the board, transforms, or is Purified (`InfusionRemoved`). Lock disables infused abilities. A Veiled board unit can't be Infused. All of it is hashed and copied with the state, so the golden hash changed again; the match is the same.
4. **New engine pieces:**
   - effects `Infuse`, `AddCategory`, `FireInfusion` and `ReactInfusion`;
   - `Spawn` with an added category (`ctx.spawnWithCategory`);
   - reactions `PLAYER_PASSED` (both a chosen and an automatic pass go through reactions, before the turn-end effects) and `DECK_CHANGED`;
   - `ctx.script(id)`: a script may ask what another card really does. The dump keyword `flanking` or `order` also marks cards that only *mention* the ability. Imperial Fleet would count itself as a Flanking unit, and Aretuza Adept would count as a Patience unit. Imperial Fleet, Viraxas and the slice 8 Patience checks now use the script. Older scripts that read `order`/`deploy` keywords are left as they are, since their behaviour is part of the regression batches.
5. **Scope:** 14 scripts.
   - *Neutral:* Trial of the Grasses, Tainted Ale, Sangreal, Eltibald.
   - *Northern Realms:* Knight-Errant, Squire.
   - *Nilfgaard:* Tibor Eggebracht, Van Moorlehem Servant, The Eternal Eclipse, Master of Ceremonies, Eternal Eclipse Deacon, Eternal Eclipse Initiate, Toxicologist, Imperial Fleet.

   Deferred:
   - Bronwen the Bold and Ale of the Ancestors: they need the *source* of a boost ("a boost from other abilities", "targeted by Mahakam Ale or Golden Froth"); Bronwen's self-boost would loop without it.
   - Renfri: replaces the leader ability with a created curse.
6. **Demo decks:** `DeckSet.INFUSED` (`InfusedDecks`).
   - Northern Realms "Knights' Oath": 25 cards, 152 provisions.
   - Nilfgaard "Eclipse": 25 cards, 153 provisions.
7. **Interpretations** (rules.md items 83–90, to verify against the client), among them:
   - Lock stops an infused reaction even when the Lock is the triggering status;
   - Toxicologist's own copy already counts as entering the deck;
   - mulligans, round draws, summons and plays from the deck don't count as deck changes.

## Consequences

- 364 scripts; 277 in-scope cards with ability text remain unscripted.
- Scripts can now query any card's script, which the next slices can use instead of keywords.
- The console shows `Infused +Category` on board cards.

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: infused random 10,000 × 2 (seeds 1, 2026: 6,212 / 3,563 / 225 and 6,150 / 3,611 / 239), tier 1 vs. random 1,000 per seat (998 and 904 wins), tier 1 mirror 1,000 (653 / 325 / 22)
