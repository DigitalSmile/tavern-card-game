# ADR 0197 — M13 planned, and slice 1: the wire, the Remote Seat and the match client

Status: Accepted (2026-10-11). Plans M13 (Multiplayer) of [ADR 0086](0086-game-flow-adopted-milestones-replanned.md) and builds its first slice. M12 is done (ADR 0180–0188).

## Context

Plan v1.0, M13:

> `:net`: length-prefixed frames over TCP with optional TLS, Remote Seat, lobby with code or address, identity, no-shows, reconnect within 120 s with a View snapshot, spectators. Embedded and dedicated host (`tavern-host`). Turn, mulligan and deck-building timers. Rule sets `open` and `run`, Characters as entrants, the multiplayer rating with `E`.
> *Exit:* game-flow scenarios 4 and 5 run between two clients on one machine and on a `tavern-host`.

Game-flow 7.5 sets the rules of the connection: clients send Intents and the Match Host answers with Views; an illegal Intent is rejected and never applied; the replay goes to both players after the Match; identity is a display name and a locally made id; the transport is length-prefixed frames over TCP with optional TLS, with no NAT traversal. Section 8 says multiplayer "adds a transport and a lobby, not a second code path".

M8 built that path ([ADR 0093](0093-m8-plan-and-slice-1-the-match-host.md), [ADR 0094](0094-m8-slice-2-the-match-screen-on-its-view.md)):

- `MatchHost` takes Intents in View aliases and answers each viewer with a `View`.
- A `PlayerOccupant` sees only its Views and gets a `Prompt` when it is to act. It answers at once or later.
- A View carries a `Snapshot` of the whole table as its viewer may know it. A client can start from any View, which also covers a reconnect.

Two things were missing:

- No View, Prompt or Action had a form outside the JVM. `Event` alone has 61 records.
- The host is single-threaded, and the network is not.

## Decision

### M13 in five slices

The owner delegated scope (`tavern-decide-content`).

| Slice | What |
|---|---|
| 1 (this ADR) | `:net`: the wire codec, frames, TCP and TLS, protocol 1, `MatchServer` with Remote Seats and Character Seats, `MatchClient`, spectators, the replay released to both players. The leak test on the wire. A player who leaves concedes. |
| 2 | The rules of the connection: a reconnect within 120 s, when the same identity takes its Seat back from a View snapshot, and the forfeit after it; the turn timer (off, 60 s or 90 s) and the 45 s mulligan timer as a rules change, where a timeout plays the default action; no-shows. |
| 3 | The lobby and `tavern-host`. The host's game setup: Mode, rule set `open` or `run`, format, Series and timers, Characters. The lobby is reached by code or address and lists entrants with ready states. In the Deck phase, decks are built hidden and checked by the host's Deck validator, under the deck-building timer. A Series of two entrants is played over the network (Lineups, Bans, rematch). The dedicated `tavern-host` launcher has its control channel; the embedded host runs in the hosting player's client. Scenario 4 runs headless between two clients. |
| 4 | Multiplayer Cups and `run`. The Tournament Controller takes remote entrants, with parallel Match Hosts and a headless Series between two Characters. Collections, Stakes in escrow and the Pot live on the host. Two no-show forfeits lose a Series. The host can pause and save, and Load reopens the lobby. Eliminated entrants watch as spectators. The multiplayer rating uses `E`, and leagues of 3, 5 and 7 get byes. Scenario 5 runs headless. |
| 5 | The pages: New game → Multiplayer, Host, Join, the lobby, the Deck page with its timer, the match screen on a `MatchClient`, reconnecting, and the result with a rematch. M13's exit: scenarios 4 and 5 between two clients on one machine and on a `tavern-host`. |

Each slice gets its own ADR and commit. Choices of content (the lobby code, the timeouts' default actions, the rating's constants) are made in the slice that needs them.

### Slice 1: what was built

**Module `:net`** (`api :host`, `implementation :json`), five packages:

| Package | What |
|---|---|
| `net.wire` | `WireCodec`, `Adapter`, `WireException`: records as JSON |
| `net.transport` | `Frames`, `Connection`, `Transport` (plain, TLS), `TlsContexts` |
| `net.protocol` | `ClientMessage`, `ServerMessage`, `Identity`, `CardFingerprint`, `Protocol` |
| `net.server` | `MatchServer`, `RemoteSeat` |
| `net.client` | `MatchClient`, `Joining`, `RefusedException` |

**The wire codec** reads each type's own shape with reflection on records and sealed interfaces. It has no hand-written codec per event:

| Java | JSON |
|---|---|
| record | an object of its components |
| member of a sealed interface | the same, plus `"@type"`: the record's simple name |
| enum | the constant's name |
| `int`, `long`, `boolean`, `String` | number, boolean, string |
| `List`, `Set` | array |
| `Map` | array of `[key, value]` pairs (the keys are ints and enums) |
| `Optional` | the value, or `null` |
| anything else | needs an `Adapter`: `CardDef` travels as its id, `UUID` as text |

- **Writing is canonical.** Sets and maps are written in key order, so the same value is the same bytes in every process. The snapshot's `Map.copyOf` orders differ per JVM.
- **Reading is strict.** Each of these is a `WireException` and never a half-read value:
  - a missing or extra member;
  - an int out of range;
  - an unknown constant or record name;
  - a duplicate set value or map key;
  - a value the record's constructor refuses.
- **Only reachable types can be made.** The reader makes only types reachable from the type asked for, so a peer cannot name a class.
- **`check(type)` walks the whole graph.** `Protocol.codec` runs it on both message types. A new event with a field the wire cannot carry fails `WireCodecTest`, not a match.

JSON rather than a binary form:

- the dependency-free `:json` already reads and writes it;
- frames can be read in a log;
- a View with its snapshot is a few kilobytes.

**Frames**: a four-byte big-endian length and then the body. An empty frame, or one over the reader's limit, ends the connection before its body is read. The limits are 64 KiB for what a host reads (clients send small messages) and 8 MiB for what a client reads.

**Transport**: `Transport.PLAIN` or `Transport.tls(context)`.

- TLS is pinned to version 1.3. A client trusts exactly the certificates in its trust store (`TlsContexts.client`). A self-signed certificate made with `keytool` is the expected setup. There is no public authority and no host name check.
- `Connection` reads and writes on two virtual threads. `send` only queues, so a slow peer never holds up the match.

**Protocol 1** has two message types:

| Direction | Messages |
|---|---|
| Client → host (`ClientMessage`) | `Hello(protocol, identity, cards, watch)`, `Act(sequence, action)`, `Concede` |
| Host → client (`ServerMessage`) | `Welcome(viewer)`, `Refused(reason)`, `Shown(view)`, `Asked(prompt)`, `Answered(verdict)`, `Released(replay)` |

- **`Act` names the prompt it answers** by the prompt's View sequence. A late, doubled or old Intent is rejected even when the same Seat is to act again: two orders in one turn, or a double click.
- **`Released` carries the replay** in `ReplayFormat`'s text, which already exists.
- **`Identity(name, id)`**: a display name of 1–24 printable characters and a `UUID`.
- **`CardFingerprint`** is the SHA-256 of every card definition's canonical JSON, in id order. Views name cards by id, so a client with another `data.json` is refused. The scripts are not in the fingerprint because a client never plays the rules: the host does.

**`MatchServer`** serves one match.

- **Seats.** Each Seat is remote (kept for an identity, or for whoever comes first) or a Character the server runs. The match starts when every remote Seat is taken.
- **Threads.** Everything that touches the `MatchHost` runs on one thread, a single-thread executor. The connections only post to it, so the host stays single-threaded as it is in-process.
- **`RemoteSeat`** is the Remote Seat adapter of game-flow 8. To the host it is one more `PlayerOccupant` that answers later; it forwards Views and prompts to its connection.
- **Spectators.** A spectator joins at any time. Its first View is the latest public one, whose snapshot is the whole table, followed by every later one.
- **The end of a match.** When the match is over, both players get the replay and every connection closes after its last frame.
- **Refusals.** The host refuses another protocol, other cards, a taken Seat, a Seat kept for someone else, and any message out of turn. It closes the connection after the refusal.
- **Leaving.** A player who leaves before the start frees the Seat. A player who leaves during the match concedes it. Slice 2 replaces the concession with the 120 s grace.

**`MatchClient`** plays a Seat for any `PlayerOccupant`, as a Match Host in-process would: `see` gets every View and `act` every prompt.

- An answer given at once goes to the host by itself. One decided later goes through `submit(action)`, which returns the verdict as a `CompletableFuture`.
- `RandomPlayer` and the tests' players play over the network unchanged. The match screen's local player will in slice 5.
- `watch(joining, watcher)` is the spectator's seat.

### Checks

- **Same play as in-process** (`MatchServerTest.twoRemotePlayersPlayAsTheyWouldInProcess`). Two `RandomPlayer`s on a server get the same Views as on an in-process host with the same seeds, fact for fact and snapshot for snapshot. The replay is the same, both clients get it, and a spectator watching from the start sees the in-process spectator's Views.
- **The leak test on the wire** (`WireLeakTest`). The first Seat plays at random through a client that reads raw frames. The second keeps its hand and passes. Every frame the first Seat receives is byte for byte the same when the second holds the Nilfgaard starter, the same deck in reverse order, or Northern Realms cards in its place (four seeds). M8's `ViewLeakTest` proves the Views hide the hand; this proves the wire adds nothing to them.
- **Every View and Prompt of real matches round-trips** (`WireCodecTest`): the five starter decks, three seeds each, both Seats and the spectator. That is more than 1,000 messages and more than 25 kinds of event.
- **The codec** (`WireCodecTest`): canonical order, every strictness rule above, a `null` and a `double` refused.
- **`MatchServerTest`**:
  - a Character's Seat on the server;
  - an Intent with no such alias rejected and the prompt left open;
  - an Intent for an old prompt rejected, then the right one applied, then the same one again rejected;
  - refusals of another protocol, other cards, a kept Seat and a taken one;
  - a Seat freed before the start;
  - concession by leaving and over the wire;
  - a late spectator starting from the latest table;
  - garbage, a frame that is not a message, an oversized frame and an Intent before `Hello` each ending the connection, after which the server still plays its match.
- **`TlsTest`**: certificates made with the JDK's `keytool`. A match under TLS; a client that trusts another certificate fails the handshake.
- **`FramesTest`**, **`IdentityTest`**, **`CardFingerprintTest`**.

## Consequences

- A match can be played between processes. Nothing in the game uses it yet: the lobby and `tavern-host` come with slice 3, and the pages with slice 5.
- A new `Event`, `Action` or snapshot field that the codec cannot carry fails a test at once. A record's components are its wire form, so renaming one is a protocol change: raise `Protocol.VERSION`.
- The Character Seat stays in the host process, as ADR 0093 kept it, so a Character on a dedicated host is never sent anything.
- Not in slice 1:
  - reconnecting (a player who leaves concedes);
  - timers;
  - the lobby;
  - more than one match per server;
  - spectator delay;
  - `tavern-host`.
