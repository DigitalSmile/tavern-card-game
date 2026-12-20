# ADR 0199 — M13 slice 3a: the lobby and the Deck phase

Status: Accepted (2026-10-11). Slice 3 of M13 ([ADR 0197](0197-m13-plan-and-slice-1-the-wire.md)) is split in three; this is the first part.

## Context

ADR 0197 planned slice 3 as "the lobby and `tavern-host`". The slice holds:

- the host's game setup;
- the lobby by code or address, with entrants and ready states;
- the Deck phase under the deck-building timer, checked by the host's Deck validator;
- a Series of two entrants over the network;
- the dedicated `tavern-host`;
- scenario 4 headless.

Scenario 4 also needs the multiplayer rating and the `E` factor of game-flow 4.1, which ADR 0197 had put in slice 4. As one commit that is too much. The milestones before it split such slices, so slice 3 is split:

| Part | What |
|---|---|
| 3a (this ADR) | Game setup, the lobby code, the lobby (entrants, ready, start), and the Deck phase: Lineups checked by the host, kept hidden, built under the deck timer. |
| 3b | The Series over the network: the Bans, each Match on a match table shared with `MatchServer`, two no-show forfeits losing the Series, a rematch, the replays. The multiplayer rating and Score with `E` (moved from slice 4). Scenario 4 headless between two clients on an embedded host. |
| 3c | The dedicated `tavern-host`: a launcher and its control channel. Scenario 4 on a `tavern-host`. |

Game-flow 7.5 gives the setup, the lobby and the Deck phase:

- **Setup**: Mode; rule set `open` or `run`; format; Series and timers; Characters; Modern rules.
- **Lobby**: "The host shares a code or an address. The lobby lists every entrant, person or Character, with a ready state. The host starts the game when all people are ready."
- **Deck phase**: "All people build at the same time, hidden from each other: Predefined decks in Classic, the full card pool in `open` … The host's Deck validator checks every deck."

## Decision

### Game setup (`net.lobby`)

**`GameSetup(mode, rules, field, format, timers, deckTimer, offFaction)`**:

| Field | What |
|---|---|
| `mode` | Classic or Modern, `profile.record.Mode` |
| `rules` | `MultiplayerRules`, `OPEN` or `RUN` |
| `field` | 2 for one Series, up to 16 for a Cup |
| `format` | `SeriesFormat`, best of 1, 3 or 5 with its Lineups and Bans |
| `timers` | `TimerRules`, ADR 0198 |
| `deckTimer` | the deck-building timer |
| `offFaction` | how a Modern deck may mix factions |

- **What it refuses:** `run` outside Modern; Classic decks that mix factions; a field outside 2–16; a zero deck timer.
- **The deck timer** is none, 3, 5 or 10 minutes; 5 unless the host picks another (decided: game-flow names the timer but not its length).
- **`series(mode, format)`** is the default for two people: 90 s turns, the 45 s mulligan, 5 minutes to build, and Modern decks under `free`.
- **`deckRules(ruleSet)`** gives Classic's rules, or Modern's `off-faction` value at the standard allowance (game-flow 4.4: outside a Run everyone plays at `S`).

**`LobbyCode`** is decided here:

- **The code is the address.** It is an IPv4 address and a port written in ten characters of Crockford's base 32, as `XXXXX-XXXXX`.
- **It is read leniently:** in either case, with `O` read as 0, `I` and `L` read as 1, and dashes or spaces anywhere.
- **It is no secret.** It carries only the address, so there is no lookup service to run (game-flow: no NAT traversal).
- **IPv6.** An IPv6 host shares its address instead.
- **Behind a router.** `LobbyServer.Builder.shared` sets the address the code tells others: a LAN address, or a forwarded port.

### The Deck validator (`net.lobby.deck`)

- **`DeckChoice`** is a Predefined deck by id, or a deck the person `Built`: a name of 1–40 characters and a `DeckList`.
- **`LineupCheck.check(setup, choices)`** runs on the host. It returns a legal `Lineup`, or every `LineupProblem`:
  - `WrongCount`: not the format's number of decks;
  - `UnknownDeck`: no Predefined deck has the id;
  - `NotPredefined`: a built deck in Classic;
  - `UnknownCard`: a card id no card has;
  - `SameFaction`: a second deck of a Home faction;
  - `Invalid`: a `DeckViolation` of the game's deck rules, so a deck over its provisions or with an unscripted card is refused too.
- **A built deck becomes a `PredefinedDeck`.** Its id is `built-<faction>`, unique because a Lineup's factions are. Its name is the person's, and it has no Plan or Habits. A Series bans decks by id, as before.
- **`fallback(setup)`**: a person with no Lineup when the deck timer runs out plays the pool's starter decks, one per faction in the pool's order (decided). A starter Lineup is legal under every Mode and `off-faction` value.

### The lobby (`net.lobby.server.LobbyServer`, `net.lobby.client.LobbyClient`)

The game moves through `LobbyPhase`: `GATHERING`, `DECKS`, `PLAYING`, `OVER`.

**Gathering.**
- People join with `Hello` until the field is full. Each says `Ready(true/false)`.
- The owner, the identity given to the builder, sends `Start`. The game starts only when the field is full and every person is present and ready.
- The owner may start from a spectator's seat. A dedicated host's controller is not an entrant.
- Someone who leaves frees their place.

**Decks.**
- Everyone builds at the same time and sends `SubmitLineup`. Each submission replaces the one before.
- The host answers `LineupChecked(problems)`; no problem means taken.
- The others see only that a Lineup is in, never its decks.
- When the deck timer runs out, anyone without a Lineup gets the fallback.
- Once every Lineup is in, the phase is `PLAYING` and `lineups()` completes. Slice 3b plays the Series from there.

**Who is who.**
- An entrant is their identity's id. One who leaves after the start keeps their place and comes back to it.
- **The lobby lists names and states only** (`EntrantView`: name, owner, present, ready, Lineup in). An id never goes to another client, because the id is what takes a Seat (ADR 0198).

**Every change** reaches every client as `Lobby(LobbyView)`: the code, the setup, the phase, the entrants, the client's own place (−1 for a spectator), and the deck time left. A request out of turn is answered with the current view; a message that is not the lobby's ends the connection.

**Not yet.** Cups (`field` over 2) and the `run` rule set are refused at `start()` until slice 4. Characters as entrants come with Cups.

### Shared with `MatchServer`

- **`HostThread`** is the one thread a host's state lives on. Posting and scheduling stop once it is closed.
- **`Acceptor`** accepts clients on its own socket and hands their openings, messages and ends to the host's thread. `Acceptor.refusal` holds the protocol and card checks.
- `MatchServer` now uses both. It behaves as before.

**Protocol 3** adds:

| Direction | Messages |
|---|---|
| Client → host | `Ready`, `Start`, `SubmitLineup` |
| Host → client | `Lobby`, `LineupChecked` |

`MatchClient` ignores the lobby's messages. The switch over `ServerMessage` is exhaustive, so a new message must be handled everywhere.

`:net` now depends on `:tournament` for `SeriesFormat`, `Lineup` and the deck pool.

## Consequences

- People can gather and build their Lineups on a host. The Series itself is 3b's.
- **The Deck phase cannot leak a Lineup.** What a person sees is the same whatever decks the other submitted (`LobbyServerTest.whatOthersSeeDoesNotDependOnTheDecks`).
- **Tests:**
  - `GameSetupTest`: defaults, deck rules, refusals;
  - `LobbyCodeTest`: a round trip over addresses and ports, lenient reading, IPv6 and garbage;
  - `LineupCheckTest`:
    - a Classic Lineup;
    - built and unknown decks refused in Classic;
    - wrong count, same faction;
    - a Modern built deck taken, or refused for too few cards or an unknown card;
    - `none` refusing another faction's card that `free` takes;
    - the fallback legal in every format and Mode;
  - `LobbyServerTest`:
    - gathering, ready and the owner's start;
    - the code leading to the lobby;
    - a full or started lobby refusing newcomers;
    - a place freed before the start;
    - Lineups checked and hidden;
    - what others see independent of the decks;
    - the deck timer's fallback;
    - coming back in the Deck phase;
    - the owner starting from the stands;
    - another protocol refused;
    - Cups refused for now;
  - `WireCodecTest`: the lobby's messages, every problem kind included.
