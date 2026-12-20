# ADR 0232 — M13 slice 4c: pause, save and Load of a hosted Cup, and scenario 5

Status: Accepted (2026-10-19). The third part of M13's slice 4 ([ADR 0202](0202-m13-slice-4a-multiplayer-cups.md)), after [ADR 0231](0231-m13-slice-4b-the-run-rule-set.md). Amends ADR 0198 (a Character's opponent who does not show up forfeits the Match to it) and ADR 0202 (a Cup can be paused, saved and loaded).

## Context

ADR 0202 left this part of slice 4:

> 4c: Pause and save on the host, Load reopening the lobby to the same identities. Game-flow scenario 5 headless.

Game-flow 7.5 gives the rules:

- **Pause and resume:** "The host can pause between Matches and save. Load reopens the lobby; people rejoin with the same code and identity."
- **The store:** the Run store is a "Local file in single-player, host file in multiplayer".

Scenario 5 plays all of it:

> The host sets up a Modern `run`: a league of six with four people and the Characters Raymond Maarloeve and Josta. … One person forfeits two Matches as a no-show and loses that Series. The host pauses and saves; the next day Load reopens the lobby and the people rejoin. Josta wins the league and picks first from the Pot; the runner-up and third place take the rest. The table lists Score and Cup bonus for people and Characters alike.

## Decision

### Pausing

- **Who and when.** The host's owner sends `Pause`, or the embedding process calls `LobbyServer.pause()`, while a Cup is under way. The lobby enters `LobbyPhase.PAUSING`.
- **Only Cups pause** (decided). A Series of two people is one sitting, while a Cup spans days.
- **What stops at once:**
  - No Series opens after the pause.
  - The Tournament Controller stops: the Characters' headless Series under way are cancelled. They are played again from the Cup's seed when the Cup goes on, as a single-player Run taken up plays them (decided: their Holdings have not changed, so they play the same).
  - `TournamentController.stop()` now stops for good: a Series recorded afterwards schedules nothing behind the save.
- **Each Series a person plays** stops at its next point between Matches (`SeriesHost.pause`). One between Matches stops now; one with a Match under way stops once that Match ends. A Series that the Match decides ends instead, and is recorded.
- **Choices not completed** — a Stake not yet settled, a Ban or a pick not yet made — are asked again when the Cup goes on. A pick is hidden until both are in, so dropping a half-made pair gives nothing away.
- **The save:**
  1. Once every Series has stopped, the lobby builds a `SavedGame`.
  2. A `GameStore` keeps it, when the host has one.
  3. Everyone gets the lobby in `PAUSED` and then `Paused(game)`, the name the store gave it.
  4. Their connections close after that last message, and the lobby closes. `LobbyServer.paused()` completes with the save, and `cup()` fails.
- **A Match under way still plays while pausing.** The lobby keeps routing a Seat's Intents in `PAUSING`.

### What is saved (`net.lobby.save`)

`SavedGame` holds:

| Part | What |
|---|---|
| `id` | the game's id, kept from save to save, which names its file |
| `setup`, `owner` | the game and its owner's identity |
| `people` | each person by place: identity id, name, multiplayer rating, and Lineup as it stands (repaired decks included) |
| `characters` | the Characters the host added, by id, so a Tier drawn at the start is not drawn again |
| `cup.seed`, `cup.seeded`, `cup.played` | the Cup: its seed, its entrants in seed order by id, and every Series recorded. The Bracket is played again from them, as the single-player Run file does. |
| `cup.holdings`, `cup.pot` | a `run`'s cards and allowances, and the Pot in the order paid |
| `cup.ended` | every Series a person finished, with its replays, so the Cup's result lists them after a Load |
| `cup.underway` | every Series a person had begun: both Lineups as it began, the Bans, the Matches and their replays, each side's forfeits and points, the Escrow once settled, and how many Matches were called, so the Match and view seeds go on where they stood |
| `cup.failures` | the Characters' Series that broke |

**Not saved:**
- the replays of the Characters' headless Series (decided, as single player lets them go);
- spectators, who rejoin as they like.

**The file.** `SavedGameCodec` writes `{"schema": 1, "game": …}` through the `json.codec` record codec, in the Run file's style: words for enums and kinds, empty `Optional`s left out. An identity's id is written as text, a time in milliseconds, and a replay in `ReplayFormat`'s text.

**The store.** `FileGameStore` keeps `<id>.json` in a directory, written through a temp file and an atomic move. A game paused again replaces its file. A name that is not a game id is refused, so a name cannot reach outside the directory.

### Loading

`LobbyServer.resume(saved, engine, pool, rules)` builds a lobby from the save.

**The lobby:**
- It opens in `PAUSED` with every person listed, away until they rejoin.
- A known identity takes its place back. Anyone else is refused, since the game has started. A person who leaves stays listed.
- The owner sends `Start` once every person is present and ready, as in a lobby that gathers.

**The Cup goes on** (`CupHost.resume`):
1. The Bracket is played again from the recorded Series.
2. In a `run`, `HostedRun` takes up the Holdings and the Pot without paying in again.
3. The finished Series are restored, and each Series under way is taken up from its saved state (`SeriesHost.restore`) with its Escrow settled (`SeriesStakes.settled`), or with a fresh Stake step.
4. The controller plays the pending headless Series.

### `tavern-host`

- **`--saves=<directory>`** gives the control server a `FileGameStore`. Every lobby it hosts saves its pause there.
- **`LoadGame(key, game)`** on the control channel reopens a kept game on a free port and answers `Hosted`.
- **Only the saved game's owner** may load it (decided). People rejoin by the new code, which is the host's address and the port the reopened lobby took.

### A Character always shows up

Scenario 5 found a slice 2 rule that is wrong next to Characters.
- **The old rule.** `MatchTable` voided a Match when every remote Seat was empty, even with a Character in the other Seat. The Series then counted a forfeit for both sides, the Character's included.
- **The new rule.** A Match is void only when nobody sits at the table. A Character's Seat is always taken, so its opponent's absence forfeits the Match to it. This is game-flow 7.5: "A person absent 120 s after a Match is called forfeits that Match."
- **The changed test.** `NoShowTest`'s void case is now two absent people. A new case has an absent person lose to a Character.

### Smaller changes

- `Entrant.Person.parse` reads a person's id back; `RunCodec` uses it too.
- `LobbyPhase` gains `PAUSING` and `PAUSED`.
- **`CupSeriesStatus.WAITING`.** A Series whose round has not begun, or which a Cup that paused has not opened yet. The Cup's view used to show every unplayed Series a person plays as `PLAYING`, a league's later rounds included.
- **Protocol 9:**

| Direction | Messages |
|---|---|
| Client → host | `Pause()`, `LoadGame(key, game)` (control channel) |
| Host → client | `Paused(game)` |

## Consequences

- **A hosted Cup survives the night**, Classic or Modern, `open` or `run`. Game-flow scenario 5 runs headless: `ScenarioFiveTest`, tagged slow, takes about 20 s.
- **What `ScenarioFiveTest` checks:**
  1. A `run` league of six, Bo3: Ann, Bob, Cid, Dan, Raymond Maarloeve and Josta. Every person builds two starting decks from the Starter pool and pays a band I card.
  2. Dan drops before the first round and loses his first Series by two forfeits.
  3. Ann pauses, and the store holds one file.
  4. The lobby is loaded from it, and all four rejoin.
  5. After the Load, all 15 Series are played. The Characters' Series is headless, and the 14 Series people played are in the result, those before the pause included.
  6. Every person's Series moved its Stake, or the two shared no band.
  7. Every allowance is its start plus 2 per Series won, plus 4 for the Cup's winner.
  8. The Pot is picked in the order the entrants finished, the winner first.
  9. No Unbound card is made or lost.
  10. The table has six rows with placings, and the winner's bonus.

  Who wins is up to the Matches, so "Josta wins" is not asserted.
- **Other tests:**
  - **`PauseTest`:** Ann pauses while her Match is held. The pause waits for that Match, then saves after it. The save holds her Series after one Match and reads back from its file. A stranger is refused by the loaded lobby, and Ann's `Start` does nothing until Bob is back and ready. The Cup ends with that Series' first Match, replay and Escrow kept, and no card made or lost.
  - **`SavedGameCodecTest`:** a save reads back as written, another schema is refused, and the store's names, replacement and refusals.
  - **`ControlServerTest`:** a kept game reopened for its owner alone, its people listed as away.
  - **Also:** `TournamentControllerTest` (a stopped controller starts nothing), `CupHostTest` (a league's later rounds wait), `EntrantTest`, `NoShowTest`, `HostOptionsTest` and `EndpointTest` (protocol 9).
- **Not here:**
  - a `run` going on into a next Cup with its Holdings, next in Next;
  - the pages (slice 5);
  - scenario 5 on a `tavern-host`, which M13's exit runs with scenario 4's.
