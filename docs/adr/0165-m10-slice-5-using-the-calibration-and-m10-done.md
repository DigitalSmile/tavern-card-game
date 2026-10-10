# ADR 0165 — M10 slice 5: the Rating against calibrated Elos, the decks' strengths in the picker, and M10 done

Status: Accepted (2026-10-10). Slice 5 of the plan in [ADR 0103](0103-m10-plan-and-slice-1-the-search.md), on the calibration installed by [ADR 0107](0107-m10-slice-4-calibration.md).

## Context

Slice 5 in ADR 0103: "Using the calibration: the Rating against each Character's calibrated Elo, the roll by rating band, deck strength in the Classic deck picker. M10 done."

What the game did before this slice:

- **The Rating** (ADR 0100) moved by the Elo rule against `StrengthTier.placeholderElo()`, the middle of the opponent's Tier band. Every T2 counted as 1200, whether zyvik (1231) or tobias-hoffman (1122).
- **The roll** (ADR 0101) drew from the Characters within one Tier of the player's rating band, by the Characters' Tiers.
- **The Random game's deck picker** listed each faction's Predefined decks by name only. Game-flow 2.5: the decks' round-robin "gives each deck a strength rating, shown in the Classic deck picker"; design system 9.3: "a Predefined deck … with the deck's strength rating".

`calibration.json` (ADR 0107, 2026-10-10) holds every Character's Elo, all 56 in their Tiers' bands, and every deck's strength, 1215 to 2008 around an average of 1500.

## Decision

1. **The Rating moves against the calibrated Elo.**
   - `Calibration.eloOf(character)`: the Character's calibrated Elo, or its Tier's band middle when the calibration has not measured it. That keeps a Character added later without a run usable (`placeholderElo` stays as that fallback).
   - `MatchReport` carries `opponentElo`. Its six-argument constructor, used by the game (`ClassicBooking`), takes it from the game's calibration. A test or a later Mode can give it outright.
   - `Booking` moves the Rating against `report.opponentElo()`. The Score still counts the opponent's Tier (game-flow 4.1's `T`), as before.
2. **The roll needs no change.** It draws by the Characters' Tiers. Game-flow assigns a Tier from measured Elo, and `M10ExitTest` holds every Character's calibrated Elo inside its Tier's band. The Tier and the calibrated Elo cannot disagree while that test passes.
3. **The decks' strengths in the picker.**
   - Each deck's button in the Random game reads "name · strength" (`Blue Stripes · 1744`, `RANDOM_DECK`, the same in both languages). A deck the calibration did not measure shows its name alone.
   - A line under the row says what the numbers are: "Each deck's strength as the calibration measured it; the average deck is 1500." (`RANDOM_DECK_STRENGTH`).
   - `RandomGameView.of` takes the `Calibration`, and `FlowScreen` passes the game's.
   - The buttons already wrap (`home-leaders`), so the longer labels need no new layout. The Random game's overrun check in `FlowScreenTest` still passes.
   - Free play keeps its picker as it was: it is the sandbox (game-flow 7.7). The Tournament's Lineup picker comes with M11 and will read the same strengths.
4. **M10 is done.** Every slice of ADR 0103's plan is done, and the exit criterion is met: each Character sits in its Tier's band (`M10ExitTest`, ADR 0107).

## Consequences

- A win now counts by the opponent's measured strength. The first win against zyvik moves a new player's Classic Rating from 900 to 928, not 927. A win against tobias-hoffman, the weakest T2, moves it less than one against vaska, the strongest.
- What M10 leaves open moves to the milestones that need it, as listed in STATUS:
  - the decks' rebalancing (1215–2008), the owner's choice with `bench` on their machine;
  - the Ladder's top rungs measured;
  - recall and pondering in the calibration;
  - the Dossier keys the search does not read yet, and known-but-hidden cards (M12).
- Tests:
  - `CalibrationTest.aMatchCountsAgainstTheCalibratedEloElseTheTiersMiddle`;
  - `BookingTest.theRatingMovesAgainstTheEloTheReportCarries`, with `aClassicWinIsBookedOnItsLaddersAndTheRatingMoves` now against zyvik's 1231;
  - `RandomGameViewTest`: a measured deck's label with its strength, in English and Russian; an unmeasured one by name; every deck of the pool measured in the game's calibration;
  - `FlowScreenTest`: the picker's label and its legend; the Records tab's Rating at 928;
  - `TextsTest`: `RANDOM_DECK` among the patterns both languages share.
