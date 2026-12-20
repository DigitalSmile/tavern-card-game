# ADR 0169 — M11 slice 4: the Tournament's pages

Status: Accepted (2026-10-10). Slice 4 of the plan in [ADR 0166](0166-m11-plan-and-slice-1-the-series.md), on the Run of [ADR 0168](0168-m11-slice-3-the-run.md).

## Context

The Run is playable headless (ADR 0166–0168). Game-flow 7.3 names the screens:

- **Game setup:** Mode, Cup (preset or custom), seed.
- **Deck:** "Classic: a faction and a Predefined deck for every Lineup slot"; design system 9.3 adds "with the deck's strength rating".
- **Run hub:** "the Bracket or league table, the next opponent with Tier, Dossier and last known deck … the Stake choice, and Save and exit".
- **Play:** "Stake, Ban if the Series has one, Matches, then the result … Back to the Run hub."
- **Cup result:** "Standings, Pot payout, Cup bonus. Then the player either enters the next Cup … or ends the Run."

New game listed the Tournament as still to come.

## Decision

1. **New game → Tournament** is open. The flow gains four places (`Flow`):
   - `Tournament` (up to New game);
   - `RunHub`;
   - `RunSeries` (up to the hub);
   - `CupResult`.
   `FlowScreen` drives them with `app.tournament`'s views and keeps the open Run as a `RunPlay`. A `RunPlay` holds the Run's session and its background threads: one fewer than the cores, daemons at the lowest priority, so the match on the screen keeps its pace. It is closed on Save and exit, at the Run's end, and when the flow is disposed.
2. **The setup** (`TournamentSetup`, `TournamentSetupView`).
   - Classic only.
   - The three presets as buttons, with a line saying what the chosen one is: its field, Tiers, bracket, best of how many, and its Lineups and Bans when it has more than one deck or any Ban.
   - A row per Lineup place: the factions no other place holds, then that faction's decks with their strengths (`Blue Stripes · 1744`, as the Random game shows them, ADR 0165). The places start on the first deck of each faction in turn, so a Cup can be entered at once.
   - The seed, shown. The Run's seed is drawn when the page opens, and the next Cup comes from it.
   - Enter the Cup.
   - With a Run under way and none open, the page offers only Continue the Run (inside its Match, at the hub, or at the next Cup's setup, where it was left) or Give it up (the file is deleted and nothing is booked).
   - Custom Cups wait. Their rules exist (`CupRules`, ADR 0167), but the page offers the presets alone.
3. **The hub** (`RunHubView`).
   - The Cup and its number in the Run, its rules, and the Run's Score.
   - The Bracket: a knockout's rounds side by side, so a Masters field of sixteen fits a 720-pixel window; a league's table in its order.
   - Then the next step:
     - the next opponent (avatar, name, Tier and its open Lineup) with Play the Series;
     - or the Cup's result once it is over;
     - or, while the other Series play, how many of the Cup's Series are done, and "You are out" when the player has lost in a knockout. The hub looks again every half second while it waits.
   - Save and exit leaves for the main menu: the Run is saved and its Series stop until it is taken up.
   - The Dossier and the last known deck of game-flow's hub wait with the Dossier's results per deck (slice 5).
4. **The Series** (`SeriesView`).
   - The opponent, "best of n", both Lineups (banned decks and decks that won marked), and each Match so far with its result.
   - Then the player's Ban when one is due; else the decks they have still to win with, one press starting the next Match on it.
   - Once the Series is over, how it ended (`RunSession.lastSeries`, the Series as it ended) and the way back to the Cup.
5. **The Match.**
   - `FlowScreen.MatchStart` carries a `TournamentMatch` (the plan and the session).
   - `TavernApp.tournamentMatch` plays it:
     - the plan's seed and decks, from where a saved Run left it;
     - against the Character, who knows its Dossier;
     - its end books it into the Run (`RunSession.played`) and shows the Match's Score and the Rating's move under the result;
     - Save and exit keeps it in progress (`RunSession.progress`).
   - The result offers Continue alone, back to the Series (`MatchScreen.again`, `MatchHud.result(…, again)`). Enter on the result does the same.
   - A Match that cannot be booked (an unwritable profile or Run) says so under the result, and the Series does not move on.
6. **The Cup result** (`CupResultView`): where the player finished, the standings, the Cup bonus and the Run's Score, then Next Cup (the setup again, for the Run's next Cup) or End the Run. Ending books the Run on the Classic ladder and tells the main menu so: "The Run is over: … to your Classic Score."
7. **The Run's file** is `run.json` beside the profile (`FlowController.withRuns`; tests use one in memory and quicker background Characters).

## Consequences

- A Tournament can be played from the menu to the end of its Run.
- Load's Saves tab does not list the Run yet. New game → Tournament takes it up.
- Looked at on offscreen pictures at 1280 × 720:
  - the setup of High Stakes with two places;
  - a Masters hub of sixteen, and a Tavern Cup's hub with its three rounds side by side;
  - a Series before and after its Match;
  - the Cup result.
  Two faults were fixed on the way:
  - the hub's next-opponent column collapsed onto the buttons (`home-character` has a zero basis outside a row; the hub has its own `hub-next`);
  - the Series' title ran under the close cross (the title is the opponent alone, "best of n" a line below).
- Tests:
  - `TournamentFlowTest`:
    - a Tavern Cup through the pages: the setup's presets and places, Enter, the hub, Save and exit and Continue, each Series and its Match, the hub waiting for the other Series, the result, the Run's end on the ladder and no Run left;
    - a Run left inside a Match taken up inside it, from the same actions;
  - `MatchHudTest.aTournamentsMatchOffersOnlyContinueWhichLeavesForItsSeries`;
  - `TextsTest`: the patterns both languages share;
  - `RunSessionTest`: the last Series as it ended.
