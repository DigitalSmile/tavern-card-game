# ADR 0095 — M8 slice 3: replay format 2, Concede and the pause menu

Status: Accepted (M8, 2026-10-07). Slice 3 of the plan in ADR 0093.

## Context

- A replay was seed, decks and actions (`tavern-replay 1`), valid "for the ruleset it was recorded with", which the file did not say. The sim's rule-variant batches (ADR 0036) worked only because the runner was handed the batch's ruleset. Multiplayer rule sets (`open`, `run`, M13) and saved matches (M9) need the replay to carry its rules.
- There was no way to give a match up. Game-flow's pause menu is "Resume · Settings · Save and exit (single-player) · Concede" (7.1, design system 9.2). The match menu offered settings, a new match, the main menu and Exit.

## Decision

### Concede is the engine's, not an action

`Engine.concede(state, player)` ends the match at once: the pending choice is closed, the result is a win for the other player, the phase is `MATCH_OVER`, and the round wins stay as they are. It returns `Conceded(player)` and `MatchEnded(result, wins0, wins1)`. It is not an `Action`: either player may concede at any time, also on the other's turn or with a choice open, so it is never among the legal actions of the player to act. Doing it in the engine, not just in the host, keeps everything that reads the state consistent: the invariants (a result exactly when over), the snapshots, the result screen and the replay hash.

`Conceded` is a new event, so the exhaustive switches had to take it: the `Redactor` (public, passed through), the console's narrator and the HUD's log ("You concede the match." / "Вы сдаётесь.").

### Replay format 2

- `Replay(rules, seed, deck0, deck1, actions, conceded)`. The old four-argument constructor remains for the standard rules without a concession. `setup(catalog)` uses the replay's rules.
- `ReplayRecorder` takes the rules from the setup, records a concession, and refuses actions after it.
- `ReplayRunner(engine, catalog)` replays under the replay's own ruleset, then the concession. The constructor with a ruleset is gone, so a caller can no longer replay under the wrong rules.
- The text format is version 2. A `rules` line follows the seed: all 17 numbers by name (`rounds-to-win 2 max-rounds 3 row-limit 9 …`) and `variants none` or labels separated by commas. A `concede <player>` line may follow the last action. Version 1 still parses (the golden replay `m1-vanilla.replay` is version 1) and reads as `RuleSet.STANDARD`; it may have no concession.

### The host and the app

- `MatchHost.concede(seat)` is accepted from any Seat while the match goes on. It records the concession and sends the Views. A deliberation taken before it is stale.
- `MatchSession.concede()` and `MatchController.concede()`: the human gives up, and an AI answer still being worked out is dropped. The change ends the match, and the presenter plays it to the result screen (defeat).
- The match menu is the pause menu. At the top are **Resume** (closes the menu) and, while the match goes on, **Concede**. Concede asks once more ("Concede the match? It counts as a defeat." with Concede and Keep playing), because a misclick would lose the match. Then come the settings under a **Settings** heading, and New match, Main menu and Exit as before. The panel's title is "Menu"/"Меню".
- **Save and exit is not offered yet.** A save needs the Record and Load (M9: "an unfinished match is saved as seed + decks + Intents and resumed by replay"). A button that only exits would say something it does not do, so until then the menu keeps "Main menu". The replay format 2 written here is what a save will hold.

### Checks

- `ConcedeTest` (rules): either player concedes, a pending choice is closed, nothing is legal afterwards, a finished match cannot be conceded, and a conceded match replays to the same hash through format 2.
- `ReplayFormatTest`: the documented layout, rules with every variant and a concession round-trip, version 1 reads as the standard rules, and malformed rules lines and concessions are rejected.
- `MatchHostTest`: a Seat concedes out of turn, the Views carry `Conceded` and `MatchEnded` and the snapshot is over, a second concession is rejected, and a deliberation goes stale.
- App: `MatchMenuTest` (Resume, the question, Keep playing, Concede), `MatchControllerTest` (a defeat, logged once), `MatchSessionTest` (a concession on the AI's turn, the late answer dropped, the replay), `MatchScreenTest` (the menu, the question, the result screen, no Concede once over). The panel was also looked at offscreen, with and without the question.

## Consequences

- Every replay written from now on says its rules. Batches with rule variants replay under them without being told.
- Slice 4 is next: the Flow controller and the new main menu (New game, Load, Settings, Quit).
