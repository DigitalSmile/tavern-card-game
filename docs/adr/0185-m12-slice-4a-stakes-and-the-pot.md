# ADR 0185 — M12 slice 4a: Stakes and the Pot, headless

Status: Accepted (2026-10-11). Part of slice 4 of the plan in [ADR 0180](0180-m12-plan-and-slice-1-the-modern-deck-rules.md), on the Collections of [ADR 0183](0183-m12-slice-3a-collections-in-a-modern-run.md) and the pages of [ADR 0184](0184-m12-slice-3b-the-modern-runs-pages.md).

## Context

Slice 4 of ADR 0180:

> Stakes and the Pot: bands, escrow in the Match Host, trade-up, the Characters' staking order, declining at half Score (`F`), the payout split, deck repair flags and the repair in the Run hub, the Characters' rebuilds between Series.

Game-flow 4.3 gives the rules, in three groups.

- **Stake per Series:**
  - the band is the highest both entrants can cover, and a person may pick a lower one;
  - each entrant stakes "one Unbound card of that band from its Lineup", and two cards of the band below may stand in for one;
  - a Character stakes "a card it earlier won from this opponent, then its highest-rated card of the band";
  - the winner takes the other's Stake;
  - an entrant may decline, which halves the Series' Score.
- **Pot per Cup:**
  - every entrant pays a card of the Pot's band at registration;
  - at the Cup's end it is split 60/30/10 by card count (6 → 4/1/1, 8 → 5/2/1, 16 → 10/4/2), or the winner takes all;
  - the winner picks first;
  - third place in a knockout is the losing semi-finalist with the higher Cup Score.
- **Guards:**
  - "A deck that contains a lost card is flagged and cannot be queued until repaired";
  - scenario 3: "With no spare card of that cost, the Reward service fills the hole with a Conscript, a Bound card."
  - 2.4 and 3.3: the Characters' Collections and allowances change during a Run, and "a new deck takes effect only between Series".

Like slice 3, slice 4 is split in two:

- **4a (this ADR)**: the headless model, played through `RunSession` and the Tournament Controller.
- **4b**: the pages: the Stake on the Series page, the Pot on the setup, the hub's repair, the payout on the Cup's result.

## Decision

1. **`tournament.stake`**, a new package:
   - `Band` (I 4–5, II 6–8, III 9–11, IV 12 and up; a card's printed provisions; under 4 in none).
   - `Stake`: one card, or two of the band below.
   - `StakeRules(on, pot, payout)` and `Payout` (`split`, `winner-takes-all`).
     - The standard rules are on and split, with the preset's Pot band (Tavern Cup I, High Stakes II, Masters III), or I for a custom Cup.
     - **With Stakes off no card is at risk**: neither a Stake per Series nor a Pot.
   - `Escrow`: `Held(band, a, b)`, or `Unstaked` for one of three reasons:
     - `stakes-off`;
     - `no-shared-band`, which pays full Score;
     - `declined`, which pays half Score: `F`, already in `Score` since ADR 0100.
   - `Pot`: who paid what. One who paid nothing still plays, but cannot win it.
   - `Transfer(card, from, to)`, with `pot` as a side.
2. **The escrow is the Series'**, not a Match Host's. A Stake covers every Match of a Series, while a Match Host plays one Match. The Series is held by the Tournament Controller, or for the player's Series by the Run's current Cup. The dedicated host of M13 holds the Run, and with it the escrow.
3. **`StakeChoices`**:
   - `offered`: the Unbound cards a deck of the entrant's Lineup holds, as many copies as both allow.
   - `covers` and `bands`: one card of the band, or two of the band below; the bands both cover, the highest first.
   - `valid`: a person's Stake checked against what they may offer.
   - `character`: a card of the band won from this opponent (the Holdings' ledger), else its highest-rated, else its two highest-rated of the band below.
   - `pot`: a Character pays the card of the band it values least (else two of the band below) out of all its Unbound cards. The Pot is paid at registration, before any Lineup, and game-flow leaves the choice open.
   - `cheapest`: the person's first offer.
   - Characters never decline.
4. **`PotPayout`**:
   - `shares(n, payout)`: the winner's and third place's counts rounded half up, third place at least one from four cards, the runner-up the rest.
   - `pay`: the first three of the Cup's order that paid in take their shares, each picking in turn by its preference; with fewer takers the last takes what is left.
   - `order`: the standings, but a knockout's third place is the losing semi-finalist with the higher Cup Score, the sum of its Series' points.
   - Characters pick by their value. The player picks the dearest cards first until 4b lets them choose.
5. **`Holdings`**:
   - keep a **ledger** of every Transfer;
   - `move` takes a card from the giver's Unbound cards (a Bound card cannot move) and gives it to the taker's Unbound cards;
   - `wonFrom` tells what a Character took from an opponent and still holds;
   - **the allowance grows when each Series ends** (`afterSeries`), and the Cup's +4 at its end (`afterCup`). ADR 0183 deferred the growth to the Cup's end; now the Characters rebuild between Series, so it counts at once.
6. **`ModernSeries`**:
   - `prepare`: a Characters' Series' Lineups rebuilt from what they hold when it begins (the rebuilds between Series), and its Escrow at the highest band both cover;
   - `offer` and `opponentStake`: the player's choices;
   - `settle`: the loser's Stake to the winner, and the winner's Series of allowance. Series end with a winner (a drawn Match is played again), so a Stake is never returned.
7. **The Tournament Controller holds the Holdings during a Modern Cup** (`CupState`, `update`), and settles every Series it records, the player's too.
   - A Character's cards change only through its own Series and the Pot.
   - A round begins once the one before it is over.
   - So a Cup still plays the same from its seed, whichever thread ends first. A Series that breaks moves no card.
8. **`Repair`**, for a person's deck. Each copy the Collection lacks leaves the deck, and in its place comes:
   - a spare card of the same provisions, one the Collection holds more copies of than the deck uses;
   - else a Conscript the deck may still take, which joins the Collection as Bound;
   - else nothing: the deck is **flagged**.

   Candidates keep to the copy limits and the `off-faction` value; a card of the lost card's type goes first.
9. **`RunSession`**:
   - `enter(rules, offFaction, stakes, lineup, pot)` checks the player's payment, has the Characters pay, moves the cards into the Pot, and repairs the player's Lineup.
   - The player's Series:
     - with Stakes off or no shared band, the Escrow is set when the Series begins;
     - else `stakeOffer()` gives the bands and the cards, and `stake(band, stake)` (the Character's by its order) or `declineStake()` sets it;
     - `nextMatch` waits for it;
     - `played` books `F` for a declined Stake, records the Series with its Escrow, and repairs the player's Lineup.
   - `flagged()` lists decks that cannot be played, and `series()` refuses to begin until they are repaired (`repair(id, list)`, between Series).
   - `finishCup()` pays the Pot out and keeps the payout in `FinishedCup.pot`.
   - `enter(rules, offFaction, lineup)` keeps entering without Stakes, as the app does until 4b.
10. **The Run file, schema 3**: a Modern Cup's `stakes` (rules, Pot, the player's Escrow), the world's `ledger`, a finished Cup's `pot`. Older files read as before.

**The floor of Conscripts** (ADR 0183's open point). Conscripts fill holes while they fit. Under `none` or `limited` a faction's own Conscripts and Neutral's are too few for a whole deck (Nilfgaard: seven cards, fourteen copies). A person could fall below the floor only after losing more than that, which the Stake rules make very unlikely in a Run. Such a deck stays flagged until repaired from the Collection. This is accepted and recorded, not built around.

## Consequences

- A Modern Cup with Stakes plays headless:
  - every entrant pays in;
  - each Series is staked (or declined) and moves its Stake;
  - the Characters rebuild between Series;
  - the player's decks are repaired or flagged;
  - the Pot is paid out to the first three that paid in;
  - Unbound cards and the Pot's are conserved throughout (`RunSessionTest`).
- The app still enters Modern Cups without Stakes. 4b adds the pages.
- Tests:
  - `BandTest` (bands, Stakes, rules, Pots, Escrows), `StakeChoicesTest`, `PotPayoutTest` (the split, the picks, third place by Cup Score), `ModernSeriesTest`;
  - `RepairTest` (unchanged, spare, Conscript, flagged), `HoldingsTest` (moves, the ledger, `wonFrom`, the allowance per Series);
  - `RunSessionTest.aModernCupWithStakesPaysThePotMovesStakesAndPaysThePotOut` and `aDeclinedStakeHalvesTheScoreAndMovesNoCard`;
  - `RunCodecTest` (schema 3), `RunTest`.
- Next: slice 4b, the pages.
