# ADR 0173 — Finished Runs in the Record and on the Records tab

Status: Accepted (2026-10-10). The first of M11's follow-ups ([ADR 0170](0170-m11-slice-5-load-and-m11-done.md)), on the Run of [ADR 0168](0168-m11-slice-3-the-run.md).

## Context

When a Run ended, its Score went on the ladders and its file was deleted. Nothing else of it was kept. Game-flow asks for more:

- **Glossary, Record:** "Score ladders, the Rating, finished Runs, Dossiers, replays, statistics, settings."
- **7.6, Records tab:** "finished Runs with final standings and Score."
- **6.6, grand master:** "he can be invited only after the player has won a Masters preset, which the Record remembers."

So expansion slice 4b, the grand master, waits on this. ADR 0170 listed four follow-ups: custom Cups, the Dossier's results per deck, watchable Series, and finished Runs. This one goes first because 4b needs it. The others follow in the order STATUS lists them.

## Decision

1. **The Record keeps the finished Runs** (`profile.record`, beside `RunMatch` and the ladders, so the package has no cycle):
   - `FinishedRun(mode, ended, cups, matches)`:
     - `ended` is when the player ended the Run;
     - `matches` are the player's `RunMatch`es;
     - `bonus()`, `score()` and `wins()` are computed from the Cups and Matches.
   - `RunCup(preset, standings, place, bonus)`:
     - `standings` are the entrants' ids, the winner first; the player's id is `player`;
     - `place` is the player's position in them;
     - `preset` is the preset's word (`tavern-cup`, `high-stakes`, `masters`), and is empty for a custom Cup. `:profile` does not know the Tournament's rules, so a word is all it keeps. That is enough to name the Cup and to remember a won Masters.
   - `Record.runs` holds the Runs in the order they ended. `withRun` adds one. `wonCup(preset)` says whether the player won a Cup of that preset in any finished Run. Slice 4b will read it.
   - A Run is kept whole, without a limit. One is a few hundred bytes.
2. **`Booking.end(record, run)`** books the Run on its Mode's ladders, as `Ladders.bookRun` did, and adds it to the finished Runs. Both happen in one profile update.
3. **`:tournament`:**
   - `Run.ended(at)` turns a Run that is not in a Cup into its `FinishedRun`. The player's place is their index in the Cup's standings.
   - `CupPreset.word()`, `CupPreset.of(rules)` (moved from the app's `TournamentTexts`) and `CupPreset.parse(word)`.
   - `RunSession.end(at)` takes the time. The flow passes `Instant.now()`, and the tests pass a fixed time.
4. **The profile file:** the `record` gets a `runs` array, written by `FinishedRunCodec`. It is left out when there are no finished Runs, so the schema stays 2:

   ```json
   "runs": [{"mode": "classic", "ended": "2026-10-10T18:00:00Z",
             "cups": [{"preset": "tavern-cup", "standings": ["player", "velerad", …], "place": 1, "bonus": 625}],
             "matches": [{"faction": "nilfgaard", "points": 162, "won": true}]}]
   ```

   A broken entry (unknown Mode, bad time, a place outside the standings, a Match without `won`, negative points) makes the profile unreadable, as a broken ladder does.
5. **The Records tab** (`app.tournament.FinishedRunsView`) shows the finished Runs between the ladders and the Dossiers, under "Finished Runs":
   - the latest Run first, each on a line: "Oct 10, 2026 · 2 Cups · 5 matches, 3 won · Score 1095";
   - under it, a line per Cup: "Masters: place 1 of 16 · won by You · bonus 625". A custom Cup is named "Tournament", as on the Run's pages.
   - "No Run has ended yet." shows when there are none.
   - The list scrolls (`.home-runs`, up to 180 px).
   - The full standings are kept in the Record but not shown on the tab. Sixteen names per Cup would push the Dossiers off the page. A Run's detail view can show them later.
   - `TournamentTexts.entrant(id)` names an entrant ("You", or the Character's name). The Cup result page uses it too.

## Consequences

- An ended Run stays in the Record with its Cups, standings and Score. The Records tab lists it, and `Record.wonCup("masters")` is the grand master's condition for slice 4b.
- Runs ended before this change were not kept; their Score is on the ladders.
- Tests:
  - `BookingTest`: an ended Run on the ladders and among the finished Runs, `wonCup` for presets and not for a custom Cup, a place outside the standings refused;
  - `ProfileCodecTest`: finished Runs read back as written, `runs` absent when empty, five broken entries refused;
  - `RunTest`: a Run in a Cup cannot end, a custom Cup kept without a preset, a preset Cup by its word;
  - `CupPresetTest`;
  - `RunSessionTest` and `M11ExitTest`: the ended Run in the Record;
  - `FlowScreenTest.theRecordsTabListsTheFinishedRunsTheLatestFirst`, and the empty note;
  - `TournamentFlowTest`: a Run ended through the screens, listed on the Records tab.
- Next of M11's follow-ups: custom Cups on the setup page, the Dossier's results per deck, the Characters' Series as watchable replays.
