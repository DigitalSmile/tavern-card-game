# ADR 0184 — M12 slice 3b: the Modern Run's pages

Status: Accepted (2026-10-11). The second half of slice 3 of [ADR 0180](0180-m12-plan-and-slice-1-the-modern-deck-rules.md), on the headless model of [ADR 0183](0183-m12-slice-3a-collections-in-a-modern-run.md).

## Context

Game-flow 7.3, the Tournament's setup:

> 1. **Mode.** Classic or Modern. …
> 3. **Modern rules.** `off-faction`, Stakes on or off, Pot band, `payout`, and the allowance numbers of 4.4.
>
> **Deck** … Modern, first Cup of a Run: the player builds the starting deck from the Starter pool under the starting Provision allowance. With a Lineup of several decks, each deck is checked against the Collection on its own, so decks may share cards. Modern, later Cups: decks come from the Collection under the current allowance.
>
> **Run hub** … the Collection and the deck builder …

Slice 3a made all of that headless. The Tournament's pages were still Classic only.

## Decision

1. **The setup page** (`TournamentSetup`, `TournamentSetupView`):
   - A new Run chooses its Mode, Classic or Modern. A Run's next Cup keeps the Run's Mode, so its Mode row is gone.
   - A Modern Cup chooses its `off-faction` value: Free (the default), "At most 6, +1 provision each", None.
   - Stakes, the Pot band and `payout` come with slice 4. The allowance numbers stay game-flow 4.4's and are not editable yet.
2. **A Modern place** chooses a faction and one of its archetype decks, as a Classic place chooses a Predefined deck.
   - Starters are left out: each shares its leader ability with an archetype deck.
   - The place holds the deck the Deck builder suggests around that deck's leader ability and stratagem, from the place's **`ModernSource`**:
     - a new Run builds from the Starter pool at a person's starting allowance (`S − 20`);
     - a later Cup builds from the player's Collection at their allowance.
   - The suggestion is `ModernDecks.player` with the archetype's ratings and taste. Changing a place, the Mode or the `off-faction` value suggests anew.
   - Under each place, a line reads "25 cards · 141 of 146 provisions", or the deck's first problem (`DeckProblem`, ADR 0183): a rule broken, or "Ramon Tyrconnel: the deck takes 1, you hold 0". When the cards make no deck at all, it says so. Enter waits until every place is clear.
   - A note says where the decks come from: "Modern: you build your decks from the Starter pool, the 94 cards of the starter decks, under a Provision allowance of 130 …", or "… from your Collection of 25 cards …".
3. **"Edit the deck"** opens the deck builder on that place's deck. Its grid holds the source's cards, at most as many copies as the source holds. Save puts the deck back in the place, around its leader ability's archetype (`TournamentSetup.edited`); Cancel leaves the place as it was.
   - For this, **`profile.deck.DeckBuilder` takes `DeckRules`**. Classic's rules are the default, so free play is unchanged.
   - Under `free` and `limited` the grid and the stratagems span every faction. `limited` refuses a seventh Off-faction card (`Refusal.TOO_MANY_OFF_FACTION`) and counts one provision more for each (`cost`).
   - The provision limit is the allowance plus the leader's bonus. The leader still steps within the Home faction.
4. **Entering**:
   - A new Modern Run is `RunServices.modernRun(seed, decks)`: the places' decks are its Collection, as in ADR 0183.
   - `RunSession.enter(rules, offFaction, lineup)` enters the Cup; Classic Cups pass `none`.
5. **The Run hub** shows "Collection: 25 cards, 7 Bound, 18 Unbound · Provision allowance 130". The allowance includes what the Cup's Series have won so far.
6. **The Cup's result** shows "Your Provision allowance: 134".
7. **Load's Saves tab** names the Run's Mode: "Modern Tournament: Tavern Cup, Cup 2 · Score 310".
8. **The result banner names the Mode's Rating.**
   - It said "Classic rating" after every match, also after a Modern Random game (ADR 0182) and a Modern Run's Match. Both moved the Modern Rating.
   - `RandomGameBooking.Outcome` now carries its Mode, `TournamentMatch.lines` takes the Run's, and both use `RandomGameBooking.rating`: "Modern rating: 900 → 916 (T1)".

## Consequences

- New game → Tournament → Modern plays a Modern Run through the pages:
  - the starting deck is suggested from the Starter pool and edited in the deck builder;
  - the Characters play decks rebuilt from their Collections;
  - the allowance grows Cup by Cup, and the next Cup's decks come from the Collection;
  - the Run saves, resumes and shows its Mode on Load.
- Slice 3 is done. Stakes, the Pot, losing and repairing cards, and the Characters' rebuilds between Series are slice 4.
- Tests:
  - `DeckBuilderTest`: Modern rules (`free` any faction and the allowance's limit, `none`, `limited`'s six and its cost);
  - `TournamentSetupTest`: Modern places built from the source, `off-faction` anew, an edited deck and its problems, the Run's Mode kept;
  - `TournamentFlowTest.aModernRunStartsFromTheStarterPoolAndCarriesItsCollectionToTheNextCup`: the Mode, the `off-faction` value, the builder and back, the hub's Collection, a whole Cup, the allowance, the next Cup from the Collection, Load;
  - `RandomGameTest.aModernMatchSaysTheModernRatingMoved`.
- The flow tests now play a drawn Bo1 again. The Run's seed is drawn anew every time, so a draw made them fail now and then.
- Known, not from this slice:
  - The hub's watch buttons can fall outside the panel for some seeds ("none of it is visible").
  - The custom Cup's deck rows overrun by 11 px at 1600 × 900.
  - The builder's leader and stratagem steppers overrun by 13 px for long names.

  STATUS lists all three.
- Next: slice 4, Stakes and the Pot.
