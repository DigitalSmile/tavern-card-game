# ADR 0200 — M13 slice 3b: the Series over the network, Score with `E`, scenario 4 headless

Status: Accepted (2026-10-11). The second part of M13's slice 3 ([ADR 0199](0199-m13-slice-3a-the-lobby-and-the-deck-phase.md)). Amended by [ADR 0231](0231-m13-slice-4b-the-run-rule-set.md): a declined Stake of a `run` halves a Score against a Remote player (`F`).

## Context

After slice 3a, a lobby ends with every Lineup checked and nothing to play. Game-flow sets what follows:

- **7.5, Play:** "Two entrants: the Series starts at once. Result screen: rematch, change decks, or leave."
- **7.5, No-shows:** "A person absent 120 s after a Match is called forfeits that Match; two forfeits lose the Series."
- **7.5, The connection:** "The replay (seed + decks + Intents) is released to both players after the Match."
- **4.1, Score:** "Against a Remote player `T` is replaced by `E = 2 × (1 − p)`, clamped to 0.2–1.8, where `p` is the expected win probability from both players' multiplayer ratings. `D` is 1." The Record keeps "a separate multiplayer rating".
- **Scenario 4:** both build, each bans one deck, one player drops in Round 2 and comes back, and both receive the replays and their Score with `E`.

`tournament.series.Series` already counts Conquest: Lineups, Bans, the decks each entrant has still to win with, and draws played again. `MatchServer` holds the rules of the connection (ADR 0198) but owns its socket. A lobby's Matches have to run over the lobby's own connections.

## Decision

### `MatchTable`: the match without a socket (`net.server`)

`MatchServer`'s core moves into `MatchTable`: the Seats, the timers, the grace, no-shows, spectators and the replay's release. It owns no socket.

- **Peers.** A server or a lobby hands the table its `Peer`s, a client's connection seen by the table, together with their `join`, `watch`, `act`, `concede` and `left`, all on the host's thread.
- **The end of a match.** A `Peer` says what becomes of its connection: `closingAtEnd` for a match served alone, `staying` for a lobby whose Series goes on.
- **`MatchServer`** is now a socket in front of one table. It behaves as before.
- **`forfeited()`** names the Seats that forfeited: a no-show, or a player away past the grace. A player who concedes loses but does not forfeit.

### The Series (`net.lobby.server.SeriesHost`)

When every Lineup is in, the lobby plays a Series of `tournament.series.Series` between its two people. The first entrant is the Series' entrant A and sits at the first Seat.

1. **Bans.** Both Lineups are shown (`DeckLabel`: id, name, Home faction; the cards stay hidden). Each entrant bans the format's count of the other's decks (`Ban`).
2. **Picks.** Each entrant picks the deck of the next Match from those it has still to win with (`Pick`). A pick is hidden from the other until both have picked. An entrant with one deck left has it picked for them.
3. **The Match** runs on a `MatchTable` over the entrants' lobby connections:
   - its seed comes from `MatchSeeds` of the Series' seed;
   - it has the game's timers, the grace (120 s) and the no-show time (120 s);
   - the people present take their Seats at once, and one who comes back to the lobby is seated again with the latest View.
   - When it ends, both get the replay.
4. **Score with `E`.** After each Match each person gets `Scored(MatchScore)`: the result, the points, `E` in hundredths, and their multiplayer rating before and after. The Elo rule (`profile.record.Rating`, K 32) moves both ratings, and the lobby shows the new ones.
5. **Forfeits.** A forfeited Match is lost. Two forfeits lose the Series. A Match nobody came to counts a forfeit for both and is called again. When both reach two forfeits, the Series is abandoned with no winner.
6. **After the Series** both may send `Again(sameDecks)`. When both want the same Lineups, another Series begins; otherwise there is a new Deck phase. Leaving is closing the connection.

**Bans and picks under a timer** (decided): when the game has a turn timer, a Ban or pick not made in 60 s (`SeriesHost.CHOICE_TIME`) is made for the entrant: the other's first deck still standing, or their own first deck left. Without a turn timer, the Series waits.

**`SeriesView`**, sent on every change as `SeriesState`, holds:
- the format;
- both Lineups' labels, the Bans and the Matches;
- the step (`BANS`, `PICKS`, `MATCH`, `OVER`);
- who has chosen;
- the client's own pick;
- the time left;
- the winner;
- the forfeits.

The lobby's `series(n)` completes with each Series' `SeriesResult`: the winner, the Matches, the replays and the forfeits.

### Score against a Remote player (`profile.record.RemoteScore`)

`RemoteScore(rating, opponentRating, result, margin)`:
- `p` is the Elo expectation;
- `E = clamp(2 × (1 − p), 0.2, 1.8)`;
- `points = round(100 × E × R) + M`, with `D` 1 and `F` 1 (an open game has no Stakes).

**The ratings are declared.** A client sends its multiplayer rating from its Record (`Rating(elo)`, 0 to 5000) after `Hello`, and the host takes it as given, as it takes the identity: there are no accounts (game-flow 7.5). The players' games book the Score and the new rating into their Records with the pages of slice 5. The host keeps neither.

### The clients (`net.client.SeatPlay`, `net.lobby.client.LobbyClient`)

- **`SeatPlay`** is the match half of a client, taken out of `MatchClient`: Views and prompts to a `PlayerOccupant`, the occupant's answers, the open prompt, its deadline and the Intents waiting for their verdicts. `MatchClient` plays one match with it.
- **`LobbyClient.join(joining, rating, listener, player)`**:
  - the `Listener` hears the lobby, the Series, the Scores and the replays;
  - the `PlayerOccupant` plays every Match;
  - `ban`, `pick`, `again`, `submit`, `concede`, `prompt` and `deadline` act for the person.
- **Coming back.** Joining again with the same identity gives back the place, the Series and the Seat in a Match under way.

**Protocol 4** adds:

| Direction | Messages |
|---|---|
| Client → host | `Rating`, `Ban`, `Pick`, `Again` |
| Host → client | `SeriesState`, `Scored` |

`EntrantView` gains the rating.

## Consequences

- **Scenario 4 runs headless** between two clients on an embedded host (`ScenarioFourTest`):
  - Modern, `open`, best of three with one Ban, joined by the lobby code;
  - both Lineups built from the full card pool and taken by the host's validator;
  - each bans one deck;
  - Bob drops in Round 2 of the first Match and comes back inside the grace, to a snapshot of Round 2;
  - both hold every replay and a Score with `E` for each Match; Ann, rated below Bob, plays for more than the base;
  - no Stake, Collection or Dossier exists on this path.

  The same on a `tavern-host` is slice 3c's.
- **Tests:**
  - `RemoteScoreTest`: equal ratings, an underdog and a favourite, the clamp, the margin;
  - `SeriesHostTest`:
    - a best of five through Bans, picks and three wins, with replays, Scores and the ratings shown in the lobby;
    - the first Score's `E` from the declared ratings;
    - two no-shows losing a best of five;
    - another Series with the same Lineups, then a new Deck phase;
  - every earlier `:net` test passes on `MatchTable`.
- **Not here:**
  - the dedicated `tavern-host` (3c);
  - Cups, the `run` rule set and Characters as entrants (slice 4);
  - booking the Score and the rating into the Record, and the pages (slice 5).
