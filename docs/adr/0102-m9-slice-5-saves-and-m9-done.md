# ADR 0102 — M9 slice 5: saves, and M9 done

Status: Accepted (M9, 2026-10-08). Slice 5, the last of the plan in [ADR 0098](0098-m9-plan-and-slice-1-the-deck-pool.md).

## Context

Game-flow 7.4 keeps a Random game left unfinished and lists it under Load; 7.6's Saves tab resumes and deletes. Since ADR 0097 the pause menu's Save and exit belongs here. The plan's Match is stored as seed, decks and Intent list, which is all a host needs to play it again. M9's exit criterion: a new player plays a Classic Random game against any of the 24, Score is booked, the Dossier is kept, and a match quit halfway resumes.

## Decision

### Resuming on a host

`MatchHost.Builder.resume(actions)` plays a saved match's actions (real ids, as its replay holds them) right after the opening, through the same path every step takes. Every step's Views go out and nobody is asked, then the match goes on. An action that no longer applies fails `start()`. The resumed host's replay is the saved one and continues from it.

`MatchSession` takes the actions (`MatchSession.of(…, resume)`) and says it `resumed()`. Its controller then opens on the table as it stands: the presenter is not handed the history to play again.

The Character's agent starts afresh with the seed the match seed gives it (`MatchConfig.tier1`). Its turn plan and samples from before the save are gone, so the match after a resume can differ from one never interrupted; the rules and the replay do not.

### The save

`profile.save.SavedGame(opponent, deck, filters, replay, saved)`: the Character and Predefined deck by id, the Random game's filters, the match so far, and when. A conceded match is over and is never saved. The profile keeps **one** (`Profile.save`, the file's `save` member, `SaveCodec`, the replay in replay format 2's text). Save and exit replaces an older one: one unfinished Random game at a time is what game-flow lists, and Runs come with their own saves (M11).

### Save and exit

`MatchMenu.Actions.save` puts Save and exit next to Resume and Concede while the match goes on. `MatchScreen.save` keeps the session's replay, and the screen then leaves to the menus. A Random game's screen gets it from `TavernApp.randomGame`, now a `RandomGamePlay(matches, save)`, which keeps the roll being played (`RandomGameRun.current`) with the replay. Free play is not kept (game-flow 7.7) and has no Save.

### Load

The Saves tab says "Random game against Zyvik · your deck Blue Stripes · <date, time>" with Resume and Delete. Resume takes the save out of the profile (a saved game goes on once) and checks it:

- its Character and deck still exist;
- its replay still plays under this build's rules.

It then starts the Random game with `RandomGameStart.resume`. The first match goes on from the replay, against the Character with its Dossier as it is now, and is booked when it ends like any other; leaving it goes back to Load. A save that no longer goes on is dropped, and the tab says why.

### M9's exit criterion

`M9ExitTest` runs it as the game does, on a new player's profile file, with a stand-in in the player's Seat:

- a Classic Random game against each of the 24 Characters plays to its end, says its Score and Rating lines, and is booked: 24 Classic matches on the ladder;
- every Character that remembers keeps a Dossier;
- a match against Zyvik is saved after 30 actions, resumed through `FlowController.resume` at the same state hash, finished and booked, and the save is gone.

**M9 is done.** Left on its line: Modern's Random game (the Deck builder, AI, M12), calibrated Elos for the Rating and the roll (M10), and the Signature rules and Flaws waiting for the search (M10).

### Checks

- `host`: `MatchHostTest` (a match cut after 30 actions resumes without asking anyone, every step seen, and ends replaying to its hash; one that does not go on is refused).
- `profile`: `ProfileCodecTest` (the save round trip with and without filters, no `save` member without one, a conceded match refused).
- `app`: `SaveAndExitTest` (Save and exit keeps the replay and leaves; no Save for a match that cannot be kept; a resumed match opens on its table, at the hash it stopped at), `FlowScreenTest` (the Saves tab resumes once and goes back to Load; Delete; a save that no longer replays is dropped with its reason), `M9ExitTest`.

## Consequences

- Runs (M11) keep their own saves beside this one; the Saves tab lists them.
- A replay viewer (Records, game-flow 7.6) can use the same `resume` to step through a finished match.
