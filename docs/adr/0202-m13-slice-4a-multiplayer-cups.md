# ADR 0202 — M13 slice 4a: multiplayer Cups under `open`

Status: Accepted (2026-10-11). Slice 4 of M13 ([ADR 0197](0197-m13-plan-and-slice-1-the-wire.md)) is split in three; this is the first part. Superseded in part by [ADR 0229](0229-refactoring-phase-7-the-record-codec-protocol-7-and-the-run-file.md): protocol 7's `CupSeries` carries a `SeriesOutcome` and the Series' sides by name. Amended by [ADR 0231](0231-m13-slice-4b-the-run-rule-set.md): a lobby takes `run`, whose Characters rebuild their decks from their cards. Amended by [ADR 0232](0232-m13-slice-4c-pause-save-and-load.md): a Cup can be paused between Matches, saved and loaded.

## Context

ADR 0197 planned slice 4 as "multiplayer Cups and `run`":

- the Tournament Controller with remote entrants and parallel Match Hosts;
- Characters as entrants;
- Collections, Stakes in escrow and the Pot on the host;
- two no-show forfeits losing a Series;
- pause, save and Load reopening the lobby;
- eliminated entrants as spectators;
- the multiplayer rating with `E`;
- byes for leagues of 3, 5 and 7;
- scenario 5 headless.

Two of these are done already: two forfeits lose a Series (ADR 0200), and the rating with `E` (moved to slice 3b). The rest is too much for one commit, so slice 4 is split as slice 3 was:

| Part | What |
|---|---|
| 4a (this ADR) | Cups under `open`, Classic or Modern. People and the Characters the host added share one Tournament Controller. A round's Series run at once: on match tables when a person plays, headless between two Characters. Byes in knockouts and in odd leagues. The table with Score and Cup bonus. Eliminated entrants and spectators watch a Series. |
| 4b | The `run` rule set. Collections from the Starter pool and the Characters' starting Collections, Stakes in escrow and the Pot, all held on the host. Allowances grow, and the Characters rebuild their decks with the Deck builder. |
| 4c | Pause and save on the host, Load reopening the lobby to the same identities. Game-flow scenario 5 headless. |

Game-flow 7.5 gives the rules:

- **Format:** "Three to sixteen play a Cup: knockout for 4, 8 or 16, league for 3 to 8."
- **Characters:** "Added by name or by Tier, any number up to the field size."
- **Lobby:** it "lists every entrant, person or Character, with a ready state … slots still empty in a knockout become byes."
- **Play:** "All Series of a Bracket round run in parallel, each on its own Match Host inside the host process; a Series between two Characters runs headless. The Cup advances when every Series of the round is complete."
- **Characters as entrants:** a Character "plays for the same Score … as a person and can win the Cup."
- **Spectators:** "Eliminated entrants and invited Spectators receive a public-information View only."

Game-flow 8 says the Tournament Controller is the "same code for single-player and multiplayer".

## Decision

### The Tournament Controller with several people (`:tournament`)

- **Entrants.** `tournament.cup.Entrant` gains two kinds:
  - **`Person(place)`**: a person of a multiplayer game, by their place in its lobby. A Cup's record goes to every client, and an identity's id takes a Seat (ADR 0198), so the place stands in for the identity.
  - **`Bye`**: nobody.
- **The field rule.** `FieldRule.Gathered()` is the field a lobby gathered. Nobody is drawn for it.
- **Cups.** `Cup.gathered(rules, seed, seeded)` builds a Cup from entrants already seeded. The Cup's check changes from "the field less one Characters" to two conditions, and every single-player Cup meets both:
  - the field is the Bracket's size, byes included;
  - the Characters are the Bracket's Characters, in seed order.
- **The controller.**
  - It plays the Series between two Characters (`Fixture.betweenCharacters`).
  - `record` takes any person's pending Series (`Cup.peoplesPending`), not only the player's.
  - `listen(listener)` hears every Series recorded, from whichever thread recorded it.
  - Single-player Cups play as before.
- **Byes.**
  - **Knockout.** Byes are seeded last, and at most half the slots are byes, so two byes never meet. Whoever meets a bye goes through without a Series: that fixture is never pending or played. The bye has no standing.
  - **League.** An odd league has one bye, seeded last. Whoever meets it rests that round. The bye has no row in the table.
- **The Cup bonus.** Without Characters in the field, `T̄` is T1's 1.0 (decided).
- **The Run file** reads and writes `person-<place>`, `bye` and the `gathered` rule. No single-player file holds them, so the schema stays at 3.

### The setup (`net.lobby`)

`GameSetup` gains `bracket` (knockout or league) and `characters`, a list of `CharacterPick`:
- `Named(id)`: one Character by name;
- `OfTier(tier)`: one Character of that Tier.

It refuses:
- a knockout outside 4, 8 or 16;
- a league over 8;
- Characters in a Series of two (a Series is between two people; decided);
- as many Characters as the field, which leaves no place for a person.

`GameSetup.cup(mode, bracket, field, format)` has the defaults of `series`.

The lobby resolves the picks when it is built:
- the named ones first;
- then each Tier's, drawn from the Characters not chosen yet with the lobby's seed;
- an unknown or doubled name, or a Tier with none left, is refused.

**The lobby lists the Characters.** Each one follows the people, always present and ready, its Lineup its own, its calibrated Elo as its rating. `EntrantView.character` holds its id. The lobby takes people up to `places()`, the field less its Characters.

**A Cup starts** when the owner says so, every person is present and ready, and there are at least three entrants with one person among them. A knockout of 8 started with five plays as a knockout of 8 with three byes. A knockout is played on the smallest Bracket of 4, 8 or 16 that holds its entrants. That is the same as filling the empty slots with byes, except that two byes never meet.

### The Cup on the lobby (`net.lobby.server.CupHost`)

- **Seeding.** Everyone is seeded by Elo, the strongest first: a person by the multiplayer rating they declared, a Character by its calibrated Elo. Ties go by the lobby's order, people before Characters. Byes come last (decided: game-flow seeds single-player Cups by calibrated Elo and has no other measure for people).
- **One controller.** The lobby builds `Cup.gathered` on its own Tournament Controller. Its workers, one thread per core, play the Characters' Series headless, as in a single-player Cup. Every Series has its seed from the Cup's seed.
- **A person's Series** is a `SeriesHost` (ADR 0200) generalized over `Contender`s, a person or a Character:
  - A Character bans and picks at once by `CharacterChoices`, as in single player. Character Lineups are open.
  - Its Seat is a Character Seat on the table.
  - A Character never forfeits.
- **Rounds.** Every Series of a round is open at the same time. The controller's listener posts each recorded Series to the lobby's thread, which opens the next round's Series that a person plays.
- **An outcome** is the Series' winner, the Matches each won and the Score each earned. A Series both entrants abandoned by forfeiting twice goes to the higher seed (decided), as a broken Series does in single player.
- **Characters' Lineups under `open`.** In both Modes a Character plays its Classic Lineup: its own Predefined deck, then the nearest decks of other factions. Game-flow 7.5: "Characters use their Predefined decks or the Deck builder." Predefined decks are legal under every `off-faction` value. The Deck builder comes with `run` (4b).
- **No Dossier.** A host keeps no Dossier, so a Character knows nothing of the people it meets.

**Score in a Cup** (decided). A person's Score depends on the opponent:

| A person against | `T` | Multiplayer rating |
|---|---|---|
| a person | `E` (ADR 0200) | moves |
| a Character | the Character's Tier, `D` 1 | stays: it is kept between people, and the Mode's Rating against calibrated Characters is a single-player book |

- **A Character's Score** against a person uses the person's rating band as `T`, as the player's band counts in single player.
- **The table** sums each entrant's Score over its Series.
- **When the Cup is over** each row adds its placing and its Cup bonus. A league's table is ordered as the league orders it. A knockout's lists the seeds, and the standings once it is over.

**Characters think off the host's thread.** Every table of a lobby runs on its one thread, and a Character's search would hold up the other tables of the round. `MatchTable.Builder.thinking(executor)` takes the search to the executor:
- the table asks the host for the `Deliberation`;
- the search runs on the executor;
- the answer comes back to the table's thread through `MatchHost.decide`.

An answer made stale by a step applied meanwhile, such as a person conceding, is dropped. A table without an executor plays its Characters inline, as before. `MatchServer.Builder.thinking` passes it on.

### Watching

- **Who.** A spectator of the lobby, whether invited or an eliminated person on a second, spectator's connection, sends `Watch(series)`. The number is the Series' index in `CupView.series`.
- **What they see.** They get the Match under way from its latest public View, and every later Match of that Series.
- **What cannot be watched.** A Series between two Characters runs headless and cannot be watched; its replays are in `CupResult.characters`. Asking for one, or for a Series that is not on, is answered with the Cup's view.
- **The client.** `LobbyClient.watch(joining, listener, watcher)` hands the public Views to `watcher`; `watchSeries(index)` sends the request.

### Protocol 6

| Direction | Messages |
|---|---|
| Client → host | `Watch(series)` |
| Host → client | `CupState(CupView)` |

**`CupView`** is sent to everyone on every change:
- the bracket and format;
- the entrants in seed order (`CupEntrant`: name, Character id, whether a knockout put them out; byes left out);
- every Series scheduled (`CupSeries`: round, slot, both entrants, −1 for a bye, status, winner, Matches and Score);
- the table (`CupRow`);
- the client's own entrant;
- whether the Cup is over.

Its status is `PLAYING`, `HEADLESS`, `PLAYED` or `BYE`. It never names an identity.

**Other changes:**
- `EntrantView` gains `character`.
- `GameSetup` gains `bracket` and `characters`.
- `SeriesResult` gains each side's `points`.
- `LobbyServer.cup()` completes with the `CupResult`: the Cup, every person's `SeriesResult`, every Characters' `PlayedSeries` with its replays, and the table.
- The lobby's package-private `Entrant` is now `Member`, since a Cup's entrants are the tournament's.
- After a Cup the lobby is over. `Again` is a Series' only, and another Cup is hosted anew.

## Consequences

- People and Characters play Cups between processes. The `run` rule set is still refused at `start()` until 4b.
- **The Tournament Controller is one for both.** Single-player Cups play as before: every `:tournament` test passes unchanged.
- **Tests:**
  - **`ByesTest`:**
    - the top seeds of a knockout of five go through their byes, and four Series are played;
    - at most half the slots are byes, seeded last;
    - a league of five rests each person once in ten Series, and the bye has no row;
    - a league of three plays three rounds.
  - **`GatheredCupTest`:**
    - a gathered Cup's invariants;
    - the controller playing the Characters' Series and taking every person's from outside, every Series heard;
    - a Cup of people alone with T1's bonus.
  - **`RunCodecTest`:** a gathered Cup with people and a bye reads back.
  - **`CupHostTest`** (over the network):
    - a league of Ann, Bob and Josta rests each once, lists everyone's Score and bonus, and plays for Josta's Tier with the rating kept;
    - a knockout of Ann, Bob and three Characters gives the Characters byes and plays their Series headless, while the loser of the first round watches the winner's semi-final with public Views only;
    - a full lobby refuses a newcomer, Tiers are drawn, and a league with one person and one Character does not start;
    - Characters resolved from the roster;
    - seeding and byes;
    - an abandoned Series going to the higher seed.
  - **`MatchServerTest`:** a Character thinking on other threads plays the same match as on the server's thread.
  - **`GameSetupTest`:** a Cup's fields and Characters.
  - **`WireCodecTest`:** the Cup's messages.
- **Two existing tests were racy:**
  - one waited on lobby views older than the second entrant;
  - others read Scores before the last ones had reached the client.

  The fixture's `SeriesPlayer` now waits for the Series' end on the client (`awaitOver`). It can also hold its prompts in a given Series until released, so a test can act while the Series is under way.
- **Not here:**
  - `run` with Collections, Stakes and the Pot (4b);
  - pause, save and Load, and scenario 5 (4c);
  - the pages (slice 5).
