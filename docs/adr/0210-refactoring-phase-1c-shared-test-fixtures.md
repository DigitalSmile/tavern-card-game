# ADR 0210 — Refactoring phase 1c: shared test fixtures

Status: Accepted (2026-10-18). Slice 1c of phase 1 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0209](0209-refactoring-phase-1b-deterministic-timing.md). Amended by [ADR 0223](0223-refactoring-phase-6-7-the-lobby-server-in-parts.md): the fixture `LobbyViews` is `SeenLobbies`, and a timer test waits for the welcome.

## Context

ADR 0204's audit found the same test helpers copied across many test classes. Copies like these drift: some of the copies of one helper checked the invariants, and others did not. The work was split by module and done in parallel, each part in its own worktree, then merged. Every copy was compared with the shared version before it was replaced, and no assertion changed.

## Decision

### rules and cards

- **`EngineHarness`** (rules' test fixtures, `rules.fixture`) holds an `Engine` and an `EffectResolver` built from the same scripts. It offers:
  - `apply`, which applies an action and then checks the invariants;
  - `play`, which plays a hand card at the right end of a row;
  - `resolve`, which resolves an effect, what it causes and the reactions;
  - `resolveAlone`, which resolves one effect only;
  - unchecked versions of both `resolve` methods.

  It replaces 29 private `apply` helpers, 9 `play` helpers and 15 inline apply-and-check pairs. It also replaces 11 of the 14 `resolve` helpers. Five of those copies never checked the invariants, and their test states would fail the check (the player to act has an empty hand), so they use the unchecked versions and keep exactly the checks they had. `EffectResolverTest`, `BasePowerTest` and `RowEffectTest` keep their own `resolve`: they collect what it produces, or run no reactions.
- **The cards `Harness`** builds its engine through `EngineHarness`. It gains `instancesOf`, `row`, `power`, `powers`, `cardIds` and `answerFirst`, which replace 39 private copies across 23 faction test classes.

### host, net, ai and roster

- **`PassivePlayer` and `WaitingPlayer`** live once, in host's test fixtures (`host.fixture`), for host's, net's and dedicated's tests. `WaitingPlayer` merges the two versions: the list of every prompt, which host's tests read, and the blocking `nextPrompt()`, which net's tests use.
- **Net's `SeriesPlayer` fixture is `ScriptedLobbyPlayer`.** The old name clashed with `tournament.play.SeriesPlayer`.
- **`AgentMatch.play(engine, seed, agent0, agent1)`** is in ai's new test fixtures. It replaces 4 copies in `SearchAgentTest`, `LookaheadAgentTest` and `PersonaTest`. It is the strictest of them: every action legal, the invariants checked after each one, and watching agents told of each action. `PersonaTest` and `playWatched` now check what they did not check before. They pass.
- **`AuditedMatch.play`** is in host's test fixtures. It plays a match on a Match Host with every state audited, to its end, then checks that its replay, written and read back, reaches the same hash. `DecksPlayTest` and `CharactersPlayTest` share it. The third copy of that loop is main code (`BatchRunner`); phase 5's `HeadlessMatch` is its home.

### render, app and tools

- **`@GpuTest`** (render's new test fixtures, `render.fixture`) carries `@Tag("gpu")` and an extension that opens the offscreen GPU once per class and injects it into constructors or methods. With no device, it skips the class before any test starts; a skip thrown inside a parameter resolver would fail the tests instead. It replaces the 7 `OffscreenGpu.open` set-up blocks and the 44 `assumeTrue(gpu != null)` calls in the six render GPU classes and `MatchScreenGpuTest`. A side effect: `GroundPassGpuTest`'s one check that needs no GPU is skipped too on a machine without one.
- **`Pixels`** holds `red`, `green`, `blue`, `luminance`, and a separate `luminance709` for the one test whose copy used another formula. It replaces 13 local helpers in the GPU tests and the copies in `BackdropMaskTest`, `InspectViewTest` and `TavernStyleTest`.
- **Logging:** one `logback-test.xml`, in render's test-fixture resources, serves app and tools. The test body lives once, in `LoggingConfigurationContract`. app and tools each keep a two-line subclass that reads its own shipped `logback.xml`.
- **`UiSession`** (app's tests, `app.fixture`) opens an offscreen session on the game's stylesheets and fonts (`UiSession.open(width, height, root)`). It also holds what `ControlProbe` held (`chosen`, `show`, `bring`, `slide`, `reveal`, `rightClick`, `clickable`, …), and `ControlProbe` is gone. It replaces 22 copies of the session set-up. The sessions that use no fonts, or their own sheets, stay as they are.
- **`FlowScreens` and `MatchScreens`** are test builders: the screen's required parts, then a setter for every other part with the defaults the tests used. Main code loses the constructors only tests called: four on `FlowScreen` (11 to 8 arguments) and six on `MatchScreen` (15 to 9 arguments). `TavernApp` uses the canonical ones. `FlowScreen.MatchStart` keeps its shorter constructors, which `FlowScreen` itself calls.
- **`MatchFixture.finish(controller[, limit])`** plays a match to its end. It replaces the copies in `M9ExitTest`, `M11ExitTest` and `WatchedMatchTest`, and three inline loops in `RandomGameMatchTest`.

### A fix to 1b

`TimerTest`'s background loop jumped the clock straight to the next timer. When it ran before Ann had sat down, that timer was the show-up time, and her Seat forfeited. It failed once in this slice's build. The loop now moves the clock on by a mulligan's time whenever a timer waits.

## Consequences

- A helper fixed or made stricter is fixed for every test that uses it. Before this, nine of the copies checked less than the others.
- New test fixtures: ai and render. host's grew. app, tools and roster now read others' fixtures.
- 1d, the split of the giant test classes, follows.
