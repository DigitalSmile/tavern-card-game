# ADR 0201 — M13 slice 3c: `tavern-host`, the dedicated host

Status: Accepted (2026-10-11). The last part of M13's slice 3 ([ADR 0199](0199-m13-slice-3a-the-lobby-and-the-deck-phase.md), [ADR 0200](0200-m13-slice-3b-the-series-over-the-network.md)). Slice 3 is done.

## Context

Game-flow 7.5 offers two ways to host, with one protocol:

| Option | Match Host runs | Hidden state | Use |
|---|---|---|---|
| Embedded | Inside the hosting player's client | Host process holds every hand; trust-based | LAN, friends |
| Dedicated | Same engine as a headless process (`tavern-host`), controlled by the host's client | No client holds another Seat's state | Anything competitive |

"`tavern-host` is the same engine jar started headless, so it adds a launcher and a control channel, not a second implementation." Scenario 4's exit runs "on one machine and on a `tavern-host`".

After 3b, a `LobbyServer` in the hosting player's process is the embedded host. The dedicated host needs three things:
- a process that loads the cards without a window;
- a way for the host's client to ask it for a game;
- the lobby's code naming the dedicated host's public address, not the client's.

## Decision

### The control channel (`net.control`)

**`ControlServer`** listens on its own port, with the same frames, codec and `Hello` checks as every host.

- The host's client says `Hello` and sends `HostGame(key, setup)` with the host's **control key**.
- The server opens a `LobbyServer` on a free port of the same address. Its owner is the client's identity, who can start it from the stands (ADR 0199) or play in it.
- It answers `Hosted(port, code, open)`.
- `CloseGame(key, port)` closes a game.
- **The key** is compared in constant time. A wrong key, or a message that is not the control channel's, ends the connection. A key must have at least 8 characters.
- `maxGames` (8 by default) bounds the games open at once; one more is refused.
- **`ControlClient`** is the host's client's side: `host(setup)` and `closeGame(port)`.

**Lobby codes from a public address.** `LobbyServer.Builder.shared` and `ControlServer.Builder.shared` now take a host, an `InetAddress`, and the code joins it to the port the lobby bound. A dedicated host binds its games on free ports, so the code must carry the bound port.

**Protocol 5** adds `HostGame`, `CloseGame` and `Hosted`.

### The launcher (`:dedicated`, the `tavern-host` application)

**`tavern-host`** takes `--name=value` arguments (`HostOptions`):

| Argument | Default | What |
|---|---|---|
| `--port` | 7530 | the control channel's port; games take free ports |
| `--bind` | 0.0.0.0 | the address to listen on |
| `--shared` | the bound address | the host the codes name: a LAN address, or the router's for forwarded ports |
| `--key` | 16 random bytes in hex, printed at start | the control key |
| `--tls`, `--password` | none | a PKCS#12 key store: TLS 1.3 for the control channel and every game |
| `--data` | `tavern.data`, `TAVERN_DATA`, `./data.json` | the card dump, as the game finds it |
| `--max-games` | 8 | the most games open at once |

- **`DedicatedHost.start`** loads the cards and the scripts and builds the engine, the deck pool and the card fingerprint. It starts the control channel and prints where it listens and its key.
- **`HostMain`** runs it until the process is stopped. `--help` prints the usage; a wrong argument prints it with exit code 2.
- `./gradlew :dedicated:installDist` gives `dedicated/build/install/tavern-host/bin/tavern-host`.

**The players' clients are the same on both hosts.** The scenario's code is shared: `OpenOneOnOne` and `ScenarioFourChecks` moved into `:net`'s test fixtures, with the cards, the players and the raw client. `java-test-fixtures` is applied to `:net`, and `:dedicated`'s tests use them.

## Consequences

- **Game-flow scenario 4 runs between two clients both on one machine and on a `tavern-host`:**
  - `ScenarioFourTest`: an embedded host;
  - `ScenarioFourOnTavernHostTest`: Ann's client hosts through the control channel and plays like Bob; the host's process holds every Seat.

  Both make the same checks:
  - the Lineups built from the full pool are taken;
  - each entrant bans one deck;
  - Bob comes back to a snapshot of Round 2;
  - both hold every replay and a Score with `E` per Match.
- **Run by hand:** `tavern-host --port=0 --bind=127.0.0.1` starts on a free port with a printed key.
- **Tests:**
  - `ControlServerTest`:
    - a game hosted and owned by the controller;
    - the code naming the shared host;
    - a wrong key ending the connection;
    - the limit of games;
    - a game closed by its port, after which it takes nobody;
    - a short key refused;
  - `HostOptionsTest`: defaults, every argument, what is not an argument, `--tls` without `--password`.
- **M13's slice 3 is done.** Not here:
  - Cups, the `run` rule set, Characters as entrants, pause and save (slice 4);
  - the Multiplayer pages, where the host's client starts an embedded host or connects to a `tavern-host` (slice 5).
