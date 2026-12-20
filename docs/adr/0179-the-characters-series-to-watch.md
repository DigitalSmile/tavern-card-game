# ADR 0179 — The Characters' Series to watch

Status: Accepted (2026-10-10). The last of M11's follow-ups ([ADR 0170](0170-m11-slice-5-load-and-m11-done.md)). It shows the Series the Tournament Controller plays ([ADR 0167](0167-m11-slice-2-cups-and-the-tournament-controller.md)) on the hub and the match screen ([ADR 0169](0169-m11-slice-4-the-tournaments-pages.md)).

## Context

Game-flow 7.3: "Other Series are really played. The Tournament Controller runs them on headless Match Hosts in background threads … Every Match is watchable as a replay."

The controller kept every Characters' Series with its replays (`watched()`, a `PlayedSeries` per fixture), but nothing showed them. The game also had no way to play a replay back on the table. The match screen only plays matches with a player or with `--autoplay`'s stand-in.

Game-flow 7.6 lists "replays of the player's Matches and of watched Series" on the Records tab. That needs a replay store in the Record, which is M14's (Records, replays and expansion).

## Decision

1. **Playback by the Seats** (`host.replay.ReplayAgent`):
   - An `Agent` that answers with the replay's next action. It counts the actions applied as it hears them (`watches`, `observed`), so asking it twice for one turn gives the same answer, and the two Seats keep in step without sharing anything.
   - An action the replay holds but the rules do not allow, or one asked for after the replay's end, is an `IllegalStateException`.
   - A conceded Match cannot be played back this way, because no Seat can concede. Characters never concede.
   - It lives in `:host`, beside the Seats. `:app` names no rules state (`ViewsOnlyTest`), and an `Agent` reads the `GameState`.
   - One agent sits in each Seat of a `MatchSession` started from the replay's setup. The human's Seat is a stand-in, as with `--autoplay`, so the match screen, the presenter and the HUD show it unchanged.
2. **`TavernApp.watchedMatch(WatchedMatch)`** builds such a controller. The table is seen from the first Seat, the Character in the second Seat is on the HUD, and nothing is booked. The match screen offers no "again".
3. **`app.tournament.WatchedMatch`** holds a Match of a Characters' Series: its replay, the Character and deck in each Seat (the Seats change every Match, `PlayedSeries.firstSeat`). `of(fixture, played, pool)` lists a Series' Matches in the order they were played. The player's own Series is refused.
4. **The pages:**
   - **The Run hub** lists "The other Series, to watch", the latest first ("Velerad 1–0 Zyvik", then Watch), in a scrolled list under the bracket.
   - **A new page, `Flow.RunWatch`** (`WatchSeriesView`), shows:
     - who played whom, and who won the Series;
     - a line per Match: "Match 1: Velerad with Siege Engineers against Zyvik with Blue Stripes · won by Velerad", then Watch;
     - Back to the hub.
   - Leaving a watched Match goes back to its Series. Esc and the cross go up to the hub.
5. **`RunSession.watched()`** returns the open Cup's Series to watch. `TournamentController.watched()` now keeps the order the Series ended in, as its comment always said; `Map.copyOf` had lost it.
6. **What is not kept.** The Series live as long as their Cup is open:
   - A Run taken up from its file plays them again from the Cup's seed (ADR 0168), so they come back the same.
   - A finished Cup lets them go.

   Keeping replays in the Record, the player's Matches with them, and opening them from the Records tab come with M14's replay store.

## Consequences

- Every Match the Characters play in a Cup can be watched on the 3D table while the Cup is on, move by move, as it was played.
- The replay viewer for the Records tab can reuse `ReplayAgent`. A Match a player conceded will need the host to apply the concession at the replay's end.
- Tests:
  - `ReplayAgentTest` (`:host`): a recorded Match played back on a host to the same hash and actions, asked twice per turn; a conceded replay refused; nothing left to play;
  - `WatchedMatchTest`: a best of three between Velerad and Zyvik played headless, each Match played back on `TavernApp`'s controller to the same actions and winner, the Seats changing; the player's Series refused;
  - `TournamentControllerTest`: the Series in the order they ended;
  - `TournamentFlowTest`: the hub's three first-round Series to watch, the Series page, a Match started without booking, back to the Series and the hub;
  - `TextsTest`.
- **M11's follow-ups are done.** Next on the plan is M12 (Modern).
