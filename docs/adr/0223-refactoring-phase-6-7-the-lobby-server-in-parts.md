# ADR 0223 — Refactoring phase 6.7: the lobby server in parts, one endpoint record, the Series host keyed by side

Status: Accepted (2026-10-18). Item 7 of phase 6 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0222](0222-refactoring-phase-6-1-the-effect-resolver-as-a-facade.md). Amends [ADR 0210](0210-refactoring-phase-1c-shared-test-fixtures.md): `TimerTest`'s match played out by timeouts waits for the seat's welcome before it moves the clock, and the fixture `LobbyViews` is `SeenLobbies`.

## Context

`net.lobby.server.LobbyServer` (640 lines) held the gathering, the Deck phase, the start of the game and what each person sees. `MatchServer`, `LobbyServer` and `ControlServer` each had a builder with the same transport, address, shared host and card-fingerprint settings. `SeriesHost` kept per-side state in `int[]` indexed by `0`, `1` and `1 - i`.

The lobby's flow, its messages, timers and outcomes, the wire and the one `HostThread` all lobby work runs on must not change.

## Decision

`LobbyServer` (477 lines, about 135 of them the Builder) keeps binding, the dispatch of what it hears, welcome, leave, start, again, close and broke, over four package-private parts:

| Part | Lines | Holds |
|---|---|---|
| `LobbyGathering` | 136 | who is in the lobby and its phase: the entrants in arrival order, the Characters added, the spectators, the owner; the checks `entrantOf`, `owns`, `full`, `connected`, `startable` |
| `DeckPhase` | 108 | the Lineup checks, the deck timer and its deadline, the starter-deck fallback; it starts the game when every Lineup is in |
| `GameLauncher` | 152 | starting the Series or Cup and the running game: the Cup, the Series' count and the futures of the Lineups, the Series and the Cup's result |
| `LobbyViews` | 70 | what each person sees: the lobby view, the broadcast, and the view with the Cup's state, which was written out four times |

How they are built:

- **The phase** lives in the gathering, so the parts need no callbacks to each other.
- **Close and broke** keep their order: abandon the game, drop the connections, fail the futures.
- **The bodies** moved unchanged.

**`net.server.Endpoint`** is the record of where a server listens:

- its fields: transport, address, an optional shared host and an optional card fingerprint;
- `LOOPBACK`, its withers, and the acceptor it makes;
- the refusal of a wrong hello, and the address told in the lobby code.

The builders of `MatchServer`, `LobbyServer` and `ControlServer` feed it from their setters, which stay, so `dedicated` is unchanged. `LobbyServer.Builder.endpoint(endpoint)` is new: `ControlServer` hands each lobby its own endpoint on port 0.

**`SeriesHost`** keys its sides, forfeits, points and Match reads by `Side`, with `EnumMap`s and `side.other()`. The wire still carries A-then-B lists and ordinals, which phase 7 changes.

The test fixture `net.fixture.LobbyViews` is renamed `SeenLobbies`, so it does not shadow the new class in the lobby's tests.

`TimerTest.aMatchNobodyAnswersIsPlayedOutByItsTimeouts` failed once more. Its background loop moves the clock 80 ms at a time, so it could pass the 120-second show-up time before Ann's hello landed. It now waits for her welcome before the loop starts; seating takes no clock time.

## Consequences

- 14 tests more in net (89 → 103):
  - `EndpointTest` 4;
  - `LobbyGatheringTest` 6;
  - `DeckPhaseTest` 4, on a `HostThread` with `ManualClock`.
- `:net:test` passed three times in a row.
- A new server takes an `Endpoint`.
