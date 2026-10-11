# ADR 0186 — M12 slice 4b: the pages of Stakes and the Pot

Status: Accepted (2026-10-11). The second half of slice 4 of [ADR 0180](0180-m12-plan-and-slice-1-the-modern-deck-rules.md), on the headless model of [ADR 0185](0185-m12-slice-4a-stakes-and-the-pot.md).

## Context

Game-flow 7.3:

- the setup's step 3, "Modern rules: `off-faction`, Stakes on or off, Pot band, `payout`";
- "Modern: the player pays into the Pot and confirms";
- the Run hub holds "the Collection and the deck builder (flagged decks must be repaired here), the Stake choice";
- "Series loop. Stake, Ban if the Series has one, Matches, then the result: Score, Stake transfer, allowance change";
- the Cup result's "Pot payout".

Slice 4a made all of it headless. The app still entered Modern Cups without Stakes.

## Decision

1. **The setup page**:
   - A Modern Cup's Stakes sit on one row: On or Off, the Pot band I–IV, and on the next row the payout ("Split 60 / 30 / 10", "Winner takes all").
   - The Pot band follows the preset chosen (Tavern Cup I, High Stakes II, Masters III) until the player picks another.
   - **The Pot**: "You pay into the Pot: Malena", with ◀ ▶ to step through the player's options, the cheapest first (`StakeChoices.options`: each card of the band, else the two cheapest of the band below). The options come from the Unbound cards the places' decks make for a new Run (`ModernSource.unbound`), and from the Collection's later.
   - A player with no card of the band reads "you play, but cannot win the Pot". Paying is not optional when the player can pay.
   - Enter passes the Stakes and the payment to `RunSession.enter`.
2. **The setup in two columns**:
   - With Stakes, a High Stakes Modern setup ran past a 1600 × 900 window, and the custom Cup's deck rows were squeezed already (ADR 0184).
   - The page now has the Cup and its rules (Mode, Cup, custom Cup, rules, `off-faction`, Stakes, the note, the Pot, the seed) at the left, 500 px wide, and the Lineup at the right, 600 px; Enter and Back stay below.
   - Their rows wrap.
3. **The Series page**:
   - Before the first Match of a Series with Stakes to set, it shows the bands both cover (the highest chosen), the player's options at the band chosen, **Stake it** and **Decline: half Score**. The decks to play come once the Stake is set.
   - It then says what the Series is played for: "Stakes, band II: you stake Malena; Adam Pangratt stakes Vrygheff.", "No Stakes: you share no band …", or "You declined the Stake …".
   - `SeriesStakes` carries this to `SeriesView`. Classic Series show nothing new.
4. **The Run hub** shows:
   - "Pot: 8 cards; you paid Malena." (or that the player paid nothing);
   - a line per deck of the Lineup with **Edit** between Series, a deck that lost cards marked "repair it before your next Series". **Play the Series** waits until no deck is flagged.
   - Edit opens the deck builder on the Collection at the allowance. Save hands the deck to `RunSession.repair`. A deck the Run refuses stays as it was, and the hub says why (`FlowScreen.RUN_DECK_PROBLEM`).
   - Editing a deck that is not flagged is how a won card gets in (scenario 2: "Back in the Run hub the player fits the new card into the deck").
5. **The Cup's result** lists the payout: "You take from the Pot: …" with the cards' names, or "Irina Renarde takes 5 cards from the Pot."
6. **A Character that does not build stakes out of all its Unbound cards** (`ModernSeries.offered`, a refinement of ADR 0185).
   - A T1 Character plays its Predefined deck as it is, so its Unbound cards are never in its Lineup.
   - Under "one Unbound card of that band from its Lineup" it could never stake, and its Signature card ("the first thing to win in that band") could never be won.
   - Characters that build still stake from their Lineup.

## Consequences

- New game → Tournament → Modern plays Stakes and the Pot through the pages:
  - the Pot is paid at the setup;
  - each Series is staked or declined on its page;
  - decks are edited or repaired in the hub;
  - the payout is shown on the Cup's result.
- Slice 4 is done. Next: slice 5, the Deck builder's search pass and tech slots, a whole Modern Cup headless and game-flow's scenarios 2 and 3 as tests: M12's exit.
- Tests:
  - `TournamentSetupTest.aModernCupsStakesFollowThePresetAndThePlayerChoosesTheirPotCard`;
  - `TournamentFlowTest.aModernCupWithStakesIsStakedDeclinedAndPaidOutThroughThePages`: the Stakes rows, the Pot and its stepper, Winner takes all, the hub's Pot and Edit, the Series staked and later declined, the payout;
  - `ModernSeriesTest.aCharacterThatDoesNotBuildStakesOutOfAllItsUnboundCards`;
  - `TextsTest`.
- The two-column setup ends the custom Cup's deck-row overruns.
- Still known:
  - the custom Cup's left column overruns by about 70 px with a hand-picked field;
  - the builder's leader and stratagem steppers overrun with long names;
  - the hub's watch buttons can fall outside the panel for some seeds.

  All three are in STATUS.
