# ADR 0207 — Refactoring phase 0: the audit's defects and the repository's hygiene

Status: Accepted (2026-10-18). Phase 0 of [ADR 0204](0204-global-refactoring-plan.md).

## Context

ADR 0204's audit found eight defects (D1–D8), two of them unverified, and some hygiene work in the build and the repository. Phase 0 fixes them before the test work of phase 1.

## Decision

### Defects

| # | Found | Fix | Test |
|---|-------|-----|------|
| D1 | `ChangeBasePower` shared tag 68 with `TurnEndTimers`, and `Flip` shared tag 69 with `TurnEndUnits`. Only their arity kept them apart. | `ChangeBasePower` hashes under 74 and `Flip` under 75. A queued effect's hash only counts while it is queued, and the golden replay ends with an empty queue. | `EffectTagsTest` reads `Effect.java` and fails when two records share a tag, when a record uses two tags, or when a permit of the sealed interface is missing from the scan. |
| D2 | Five tool configs looked up the data file themselves: `$TAVERN_DATA` before `-Dtavern.data`, the opposite of `DataFile`. Grabber and card-import ignored the property. | `DataFile.named()` gives the file the settings name, without a default and without checking that it exists. `Args.dataFile()` takes `--data`, else that. The tools that need a file fail with the usage text; vfx and premium-coverage fall back to `DataFile.DEFAULT`; cues keeps it optional. The usage texts and `docs/tools` give the new order. | `DataFileTest`, `ArgsTest` |
| D3 | A Series between Characters that throws goes to side A without points. Only tests read `failures()`. | The rule stays (ADR 0166: A is the higher seed). Now it is not silent: `TournamentController` logs each broken Series as an error through `System.Logger`, so the libraries need no logging dependency. The app routes `System.Logger` to Logback with `slf4j-jdk-platform-logging`; without it, the JDK prints to stderr, as in `:sim`. `RunSession.failures()` and the multiplayer `CupResult.failures` carry the list. | `TournamentControllerTest` breaks every Characters' Series through a throwing `LineupSource`: each goes to A, 0–0, and is listed. `CupHostTest` and `RunSessionTest` expect no failures. |
| D4 | `BoardScene.lights/ribbons/decals/waves` each worked out the cards' positions again, at their own reading of the clock. | `BoardScene.vfx()` reads the clock once, works out the positions once, and returns a `VfxFrame` record (time, lights, ribbons, decals, waves). `BoardRenderer` asks for it once a frame and gives the particles its time. The four accessors are gone. | `BoardSceneMotionTest.aFramesEffectsReadTheClockOnce` |
| D5 | The dump and the art set reached tests only as system properties, so Gradle's build cache could serve a stale result after the pictures changed. | Only `:app`'s tests read them. Their `Test` tasks declare as inputs the folders of the dump the game reads (`art/max`, `atlas`, `ui/ss/font`, `premium-baked`) and the art set, with relative paths. The dump's 24 GB of video sources stay out. Phase 4 moves this into the `tavern.data-tests` convention plugin. | The build |
| D6 | `PremiumBake` wrote its face sheets with `ImageIO.write`, without `PngFiles`' atomic `.part` move. | It reads and writes through `PngFiles`, and its private copy of `read` is gone. | `PremiumBakeTest` checks that no `.part` file is left. |
| D7 | Confirmed: a lobby left `ControlServer`'s `games` only through `CloseGame`, so a lobby whose host client crashed, or that everyone left, held a `maxGames` place for ever. | A lobby that nobody is connected to for its grace closes itself: nobody came, or everyone left. Entrants who are present count, and so do spectators. Each time the lobby empties, it starts a new grace and the older checks lapse. `LobbyServer.closed()` completes on any close, and `ControlServer` then drops the game. | `ControlServerTest.aGameNobodyIsInClosesItselfAndFreesItsPlace` |
| D8 | Confirmed: `GameState.hash()` left out `startingCards`, which `fromStartingDeck` (Devotion, Assimilate) reads. | It is hashed after the instance count, in `hash()` and `searchKey()`. It is constant within a match, so the AI's transposition lookups find the same positions as before. | `GameStateTest.hashAndSearchKeySeeWhichCardsCameFromTheStartingDecks` |

### Hygiene

- `.idea/claudeCodeTabState.xml` and `.idea/gradle.xml` are no longer tracked, and `.gitignore` lists them.
- The root project applies `base` instead of `java`, so it no longer builds an empty jar.
- net, profile and tournament no longer depend on `testFixtures(:rules)`, which none of their tests used. net no longer lists `:cards` for its tests, which already get it from net's own test fixtures.
- The client research sweep moved to `docs/research/client-rules-sweep-2026-10-05.md`, and rules.md links there.
- The empty packages `tools.geom`, `tools.atlas.manifest` (main and test) and `tools.grabber.output` (test) are gone.

Not done: deleting `docs/run/` and `docs/roster/`. That is open question 1 of ADR 0204, and the owner has since staged the fourth run's delivery there.

## Consequences

- Every `GameState` hash changes value once. Replays and the batch runner compare hashes made by the same build. The only recorded hash, the golden replay's in `ReplayRunnerTest`, was updated (`f1e460e3a4b99b27`); the match it replays is unchanged.
- `ChangeBasePower` and `Flip` change hash too. Gameplay is unchanged, so the calibration is unaffected.
- A dedicated host frees its places by itself. A lobby that nobody joins within the grace (120 s unless set) is gone, and the host's client must host it again.
- A broken Characters' Series now shows in the game's log. `RunSession` and the multiplayer `CupResult` carry the list too, but no page shows it yet.
- `NoShowTest.anEmptySeatForfeits` failed once while this was built: under the parallel build's load, the client connected after the 300 ms show-up, when the server had stopped accepting. It is one of the real-time timers that phase 1 replaces with an injected scheduler.
