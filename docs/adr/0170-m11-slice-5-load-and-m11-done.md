# ADR 0170 — M11 slice 5: the Run on Load, and M11 done

Status: Accepted (2026-10-10). Slice 5 of the plan in [ADR 0166](0166-m11-plan-and-slice-1-the-series.md).

## Context

M11's exit criterion (plan v1.0): "a Run of two Classic Cups is played, saved and resumed at the Run hub and inside a Match." Slices 1–4 built the Series, the Cups, the Run and its pages (ADR 0166–0169). A Run left for the main menu could be taken up only through New game → Tournament. Game-flow 7.3: "Load resumes at the Run hub or inside the Match."

## Decision

1. **Load's Saves tab lists the Run**, above the unfinished Random game:
   - where it stands: "Tournament: Tavern Cup, Cup 1 · Score 0", or between Cups "Tournament: 1 Cups played · Score 162";
   - Resume, which takes it up inside its Match, at the hub, or at the next Cup's setup, as New game → Tournament's Continue does;
   - Delete, which gives it up with nothing booked.
   A Run open in the game is not listed. "No saved games yet" shows only when there is neither a Run nor a Random game.
2. **`M11ExitTest`** checks the criterion with the game's own pieces:
   - a Tavern Cup and then High Stakes (two decks) in one Run;
   - the player's Matches are `TavernApp.tournamentMatch`'s controllers, with `--autoplay`'s stand-in in the player's Seat, booked into the Run as the match screen books them;
   - the Run is saved and taken up from its file at the hub (after entering the first Cup) and inside a Match (thirty AI turns into the second Cup's first Match);
   - the Match taken up reaches the same state hash and plays on;
   - the Run ends with its Score on the Classic ladder and no Run file left.
3. **M11 is done.** These follow-ups go to STATUS:
   - custom Cups on the setup page (their rules exist, ADR 0167);
   - the Dossier's results per deck, for the Characters' Bans of the player's decks and for the hub's "Dossier and last known deck";
   - the Characters' Series as watchable replays: kept in memory by the Tournament Controller, not yet saved or shown;
   - finished Runs in the Record and on the Records tab.
   None of them is in the exit criterion.

## Consequences

- A Tournament can be left and taken up from Load, as the Random game can.
- Next on the plan is M12 (Modern), which needs Collections, Stakes and the Pot on top of this Run. Expansion slice 4b, the grand master, needs a won Masters Cup in the Record, so it waits for the finished Runs.
- Tests:
  - `M11ExitTest`;
  - `TournamentFlowTest.loadsSavesTabListsTheRunAndResumesOrDeletesIt`.
