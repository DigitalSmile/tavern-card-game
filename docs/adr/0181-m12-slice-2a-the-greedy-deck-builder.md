# ADR 0181 — M12 slice 2a: the Deck builder's greedy pass, the Characters' pools

Status: Accepted (2026-10-10). Part of slice 2 of the plan in [ADR 0180](0180-m12-plan-and-slice-1-the-modern-deck-rules.md). Slice 2 is split in two. 2a is the headless Deck builder and the Characters' Unbound pools. 2b is the Modern Random game, which uses them, with the belief in Modern and the neutral card back.

## Context

Game-flow 3.3, Character deck building:

> A Character in a Modern Run owns a Collection: its Predefined deck as Bound cards, plus an Unbound pool (2.3) … The Deck builder turns that Collection into the deck it plays, under the Character's Provision allowance. The leader ability never changes … Inputs: Collection, allowance, `taste`, the `off-faction` value, and the card ratings. A card rating is the average evaluation swing a card produced per provision in the calibration logs, stored per archetype.
> 1. Greedy pass (T2 and up). Fill the deck from the Collection by `rating + μ · taste` per provision, subject to deck size, provision limit and copy limits. `μ` falls with Tier, so a T2 deck stays close to its archetype and a T4 deck mixes more freely.

Game-flow 2.3 gives each Tier its Unbound pool (4, 8, 12, 16 cards, every card for T5) and its Deck builder (T1 off and plays the Predefined deck, T2 greedy, T3–T4 greedy and search). Game-flow 4.3 says a Character's Unbound pool "includes its Signature card", "the first thing to win in that band". The Profiles have no `pool` or `taste` yet (2.2 lists both). The calibration measured each Predefined deck's cards (`Calibration.cards`, ADR 0107): 462 cards in the 40 decks.

## Decision

1. **`roster.build`**, a new package:
   - **`CardStock`**: what a builder builds from, card id to copies.
   - **`CardRatings`**: a card's rating in an archetype (a Predefined deck's id).
     - A card measured in that deck has its measured rating.
     - A card measured only in other decks gets half its mean (`FOREIGN`). It was measured among other cards, and picking the best of hundreds of such means favours lucky values over good ones. A first version without this swapped nine to twelve cards into every deck, at every Tier.
     - A card no deck held rates 0.
   - **`Taste`**:
     - A Character's taste is its Predefined deck's.
     - The deck's own cards suit it fully (1).
     - Any other card suits it by the mean, over its categories and keywords, of the share of the deck's cards that have each.
     - A taste in a Character's file can replace it later (game-flow 2.2).
   - **`DeckBuilding`**, by Tier:
     - whether the Tier builds (T1 and T5 do not);
     - `μ`: T2 1.0, T3 0.6, T4 0.3;
     - the Unbound pool's size: 4, 8, 12, 16, and 0 for T5 until the grand master.

     `TASTE_SCALE` (20) makes a full taste worth 20 rating points × `μ`, about the spread of most cards' ratings.
2. **`GreedyBuilder.build(leader, stratagem, stock, deckRules, value)`**:
   - The leader ability and stratagem stay.
   - Every copy the stock and the copy limits allow is ranked by its value, best first. The ratings are already per provision, so the value is used as it is.
   - A card is taken only when the slots left can still be filled within the provision limit, with enough units and within `limited`'s six Off-faction cards. The deck is therefore always legal under `DeckRules`, and none is built when the stock cannot make one.
   - Under `none`, Off-faction cards are left out. Under `limited`, they cost their extra provision.
3. **`CharacterDecks(catalog, rules, ratings)`**:
   - **`value(character)`**: the rating in the Character's archetype plus `μ` × 20 × taste.
   - **`deck(character, stock, deckRules)`**: the greedy pass, or the Predefined deck for a Tier that does not build.
   - **`signature(character, cards)`**: the gold of the Home faction the Character values most among the cards its deck lacks. Examples: Zyvik's is Leticia Charbonneau; Irina Renarde's is Ramon Tyrconnel.
   - **`pool(character, cards)`**: the Signature card, then the Home or Neutral cards it values most among the rest. One copy each, as many as its Tier holds.
   - **`collection(character, cards)`**: the Predefined deck and the pool, the Collection outside a Run.

   The pools are derived when asked for, not written into the Character files. They follow the calibration and the card pool. A Run will keep each Collection in its file (slice 3), so a new calibration does not change a Run under way.

Built at `S` from their Collections, the Characters' decks swap in on average 4.8 cards at T2, 7.7 at T3 and 8.8 at T4. T1 Characters keep their Predefined decks.

## Consequences

- Every Character has a Collection and builds a legal deck from it at its Tier's starting allowance (game-flow 4.4: T2 `S − 12`, T3 `S − 5`, T4 `S`). Nothing plays these decks yet; slice 2b does.
- The coverage guard of game-flow 4.3 (every ownable card in the Starter pool or some Character's pool) is not met by derived pools of 4–16 cards. The T5 backstop meets it once the grand master arrives (expansion slice 4b). Slice 3 checks it.
- Tests:
  - `GreedyBuilderTest`: the best cards within the limit, legal; Off-faction under `none`, `free` and `limited`; a small allowance keeping enough units; no deck from too few or too dear cards; a stock's copies;
  - `CharacterDecksTest`: every Character's pool with its Signature gold first, Home or Neutral, outside its deck, the same every time; every Character's legal deck at its Tier's allowance (T1 its Predefined deck); swaps rising with Tier; taste and ratings.
- Next: slice 2b, the Modern Random game.
