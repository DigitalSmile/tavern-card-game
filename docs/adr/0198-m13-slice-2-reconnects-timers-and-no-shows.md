# ADR 0198 — M13 slice 2: reconnects, the timers and no-shows

Status: Accepted (2026-10-11). Slice 2 of M13 as [ADR 0197](0197-m13-plan-and-slice-1-the-wire.md) planned it. Amended by [ADR 0232](0232-m13-slice-4c-pause-save-and-load.md): a Match is void only when nobody sits at its table; a Character's absent opponent forfeits it.

## Context

Game-flow 7.5 sets three rules for a match between people:

- **Disconnect.** "The Seat has 120 s to reconnect and receives a View snapshot. After that the Match is forfeited."
- **Timers.** The turn timer is off, 60 s or 90 s, and the mulligan timer is 45 s.
- **No-shows.** "A person absent 120 s after a Match is called forfeits that Match; two forfeits lose the Series."

rules.md lists the timers as a planned rule change for M13. Slice 1 left two gaps: a player who left conceded at once, and a Seat nobody took kept the match waiting forever.

Two facts shaped the design:

- **The engine has no clock and must stay deterministic:** replays, the sim and the search depend on it. A timeout is therefore a host decision, and what it plays is an ordinary action that the replay records like any other.
- **A View carries a snapshot of the whole table as its viewer may know it** (ADR 0094). A player coming back needs the latest View and nothing else.

## Decision

### The timers, in `:host` (`host.clock`)

**`TimerRules(turn, mulligan)`**:
- `NONE` for single-player.
- `multiplayer(turn)`: a turn timer of none, 60 s or 90 s (`TURN_CHOICES`), and the 45 s mulligan timer.
- A timer must last some time.

**`SeatClocks`** follows each Seat's clock from the public events. A plain value: the caller passes the time, so tests need no waiting.

- A Seat's clock starts at its first prompt of a turn or a mulligan.
- One clock covers every prompt of that turn: the card, its choices, orders, and ending the turn. Answering a choice does not buy more time.
- The clock starts anew in three cases:
  - the Seat's `TurnStarted`;
  - its `MulliganStarted`;
  - the Seat is asked after the other one was, as for a choice in the other player's turn.

**`Timeout`** is what the host plays when the time runs out (decided here):

1. In the mulligan, the player keeps their hand (`EndMulligan`).
2. Asked a choice, the host takes a random option.
3. After their card, the turn ends (`EndTurn`).
4. Otherwise a random card is played (a unit on a random legal row and place, or a special), as tavern plays one. With none to play, the player passes.

A choice or an order that the card brings is asked again. Its time has run out too, so a timed-out turn plays through to its end.

**`MatchHost`**:
- `timeout(seat)` plays that action for the Seat to act. It is rejected unless the Seat is a player who was prompted and has not answered.
- The random picks come from their own `Pcg32` stream of the View seed.
- `phase()` tells a mulligan from a turn.

The engine is unchanged. rules.md's timers row is done; it lives in the host.

### The server (`net.server.MatchServer`)

**Timers** (`Builder.timers`). When a remote Seat is asked:
- `SeatClocks` gives the deadline, and a timeout is scheduled on the match's thread.
- When the timeout fires and the prompt is still open:
  1. the client gets `Expired(sequence)`;
  2. the host plays the timeout;
  3. the Views that follow show what was played.

**Reconnects** (`Builder.grace`, 120 s by default).
- A Seat belongs to the identity that took it.
- When the player's connection drops during the match, the Seat waits. A grace task, numbered by the absence, forfeits the Seat if the player is still away when it runs. A later absence has its own number, so an older grace never fires.
- A `Hello` from the same identity takes the Seat back. The player gets:
  - `Welcome`;
  - the latest View, whose sequence skips the steps missed;
  - the open prompt with its time left.
- A new connection of the same identity replaces an older one that is still open, and closes it: the connection the server still believes in may be dead.
- Timers run while the player is away. With timers the match goes on; without them it waits for the player or the end of the grace.

**No-shows** (`Builder.showUp`, 120 s by default, counted from the server's start, when the Match is called).
- A remote Seat nobody took by then forfeits: the match starts and that Seat concedes at once.
- If no remote Seat was taken, the match is void: `finished()` fails with `NoShowException(seats)`.
- Two forfeits losing a Series is the Series' rule, in slice 3.

The server stops taking clients once its match is over.

### Protocol 2

| Message | What |
|---|---|
| `Asked(prompt, timeLeft)` | the prompt with the time left when a timer runs, so a client counts down on its own clock |
| `Expired(sequence)` (new) | the time of the prompt after View `sequence` ran out |

- The codec carries a `Duration` in milliseconds (`Adapter.ofLong`).
- A version 1 client is refused.

### The client (`net.client.MatchClient`)

- `deadline()` gives the open prompt's deadline on this machine's clock.
- `Expired` closes the prompt.
- To come back, a client joins again with the same identity. The occupant then gets the latest View, which may skip steps, and the open prompt.

### The identity's id is a secret

A Seat goes to whoever presents its identity's id. The lobby of slice 3 shows names only and never sends an id to another client.

## Consequences

- A lost connection costs a player nothing if they come back within the grace. A player who does not answer cannot stall a timed match.
- The replay of a timed-out match replays as any other: the timeouts' actions are in it.
- **Tests:**
  - `host.clock`: `TimeoutTest` (the four cases, the picks repeatable by seed), `SeatClocksTest` (the mulligan, a turn's prompts sharing a clock, the next turn, a choice in the other's turn, no timer), `TimerRulesTest`;
  - `MatchHostTest`: a timeout only for the prompted Seat; a whole match of timeouts replays to its hash;
  - `ReconnectTest`:
    - back to the same question and table;
    - the steps missed while away skipped, with round 2's question waiting;
    - a new connection replacing the old;
    - the Seat lost after the grace, and the server closed after the match;
  - `TimerTest`:
    - a match nobody answers, played to its end by timeouts, every prompt with its time and every prompt expired;
    - a match answered in time, the same as in-process;
    - the client's deadline;
  - `NoShowTest`: an empty Seat forfeits; nobody came is void;
  - `MatchServerTest`: a player who leaves forfeits after the grace, not before;
  - `WireCodecTest`: prompts with and without a time round-trip.
- **Not here:**
  - the deck-building timer, with the Deck phase (slice 3);
  - two forfeits losing a Series (slice 3);
  - the lobby (slice 3);
  - a reconnect to a lobby or a saved Run (slice 4).
