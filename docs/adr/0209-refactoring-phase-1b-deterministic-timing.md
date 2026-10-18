# ADR 0209 — Refactoring phase 1b: the hosts' clock, cancellable timers, and waits that do not guess

Status: Accepted (2026-10-18). Slice 1b of phase 1 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0208](0208-refactoring-phase-1a-retired-tests-and-tags.md).

## Context

The multiplayer tests ran their timers on real time: show-up times of 300 ms, graces of 200–300 ms, turn timers of 80–120 ms, and a 300 ms deck timer. They passed when the machine was quiet. `NoShowTest` failed under the parallel build's load in phase 0. Four places kept a generation counter so a stale timer would do nothing: the lobby's deck round, the Series host's choice, a remote Seat's absences, and the empty-lobby check from ADR 0207. Tests elsewhere slept a fixed time to show that something did not happen, or polled in loops of their own. `LoadingScreenTest` failed twice in phase 1a's runs.

## Decision

### The hosts' clock (`net.server.clock`)

- **`HostClock`** is an `InstantSource` that also schedules tasks (`schedule(delay, task)`). `HostClock.system()` runs the tasks on one daemon thread that every host shares; a task only posts to its host's thread.
- **`HostThread`** takes a clock (the system's unless given). `later` returns a **`Delay`** that can be cancelled. A timer cancelled on the host's thread never runs, even when it has fallen due and waits in the queue: the thread checks the flag before it runs the task. Closing the thread cancels the timers not yet due.
- **The generation counters are gone.** `LobbyServer` keeps the deck timer and the empty-lobby grace as `Delay`s, `SeriesHost` the time to ban or pick, and `RemoteSeat` the grace of a player who left. Each is cancelled where the counter was bumped: a new round or step, or the player coming back.
- **The builders take the clock:** `MatchServer.Builder.clock` and `LobbyServer.Builder.clock` (a lobby's Matches share it). They replace `time(InstantSource)`, which no test used. `MatchTable` reads the time from its thread's clock.

### Test fixtures

- **`ManualClock`** (net's test fixtures) is a `HostClock` the test moves. `advance` calls the tasks that fall due on the way, in time order, at their own times. `next` jumps to the first task waiting. `awaitWaiting` waits for a timer to be set.
- **`Eventually`** (new test fixtures of `:host`, which net, tournament and app share) waits for another thread's work: `until(condition, what)` or `value(found, what)`, polling every 5 ms, failing after 120 s or a given limit. It replaces the hand-rolled loops in `OpenOneOnOne`, net's `SeriesPlayer.await`, `ReconnectTest`, `MatchServerTest`, `TimerTest`, `ControlServerTest`, `RunSessionTest` and `PlayerDecoderTest`.
- **A test of something that must not happen asks a question instead of sleeping.** `LobbyServerTest` and `CupHostTest` sent a start the lobby refuses, and then slept. The lobby answers a refused start with the lobby as it stands, so the test now waits for that answer and then checks the phase.

### The tests moved onto the clock

- `NoShowTest`: the show-up time passes only after Ann has sat down.
- `TimerTest`: a background loop lets each prompt's time run out as soon as its timer is set.
- `MatchServerTest`: the grace passes on the clock. Just short of the grace, the match is not over.
- `ReconnectTest`: the grace passes on the clock.
- `SeriesHostTest`: the two forfeits happen when the clock passes the show-up time; no real choice time can expire.
- `LobbyServerTest`: the deck timer runs out when the test advances it.
- `ControlServerTest`: the empty game's grace passes on the clock. Ann looking in and leaving, which ADR 0207 had to drop as timing-dependent, is back.

### Elsewhere

- **`LoadingScreen`** puts its limit on the host's timers (`Host.after`). In an offscreen session those run on the session's clock; it falls back to the JDK's delayer only without a host. `LoadingScreenTest` advances the session 60 ms instead of sleeping.
- **`BoardSceneTest`**'s nine scenes that read the system clock read a clock that never moves.
- **`TournamentFlowTest.awaitHub`** stepped the screen at most 600 times while the Characters' Series ran on real threads. It now steps until the hub offers its button, bounded by real time (`Eventually`). Its Run is seeded anew each time, and a drawn Match is played again, so the ladder counts every Match played, not one per Series. That assertion failed once in this work.

### Left as they are

- `MatchScreenTest.settle()` advances the offscreen session's own clock by 8 s, so it is deterministic already. Phase 1d's split may revisit it.
- `LabScreenTest` counts poll ticks; the file's time is set by the test.
- `InspectVideoTest` plays a real video, and `MatchSessionTest`'s spin is an agent pondering until it is told to stop.

## Consequences

- No multiplayer test waits on real time for a timer. A slow machine makes them slower, never wrong.
- `HostClock.system()` adds one shared daemon thread for every host's timers. Before, each host had its own scheduled executor.
- 1c (shared fixtures) and 1d (splitting the giant test classes) follow.
