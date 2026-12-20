# ADR 0204 — The global refactoring plan: tests, docs, dead code, build, shared code, god classes

Status: Accepted (2026-10-18), done. Its phases are ADRs 0207–0230 ([index](README.md)); phase 8 ([ADR 0230](0230-refactoring-phase-8-the-card-files-by-set.md)) is the last. Amended by [ADR 0213](0213-refactoring-phase-3-dead-and-test-only-code.md), which records the owner's answers to the open questions. The owner asked for a whole-codebase refactoring plan that also covers stale documentation and unnecessary tests. Each phase below becomes its own ADR and commit when it is taken up.

## Context

At M13 slice 4a the codebase has 16 modules: 111k lines of main code and 77k lines of tests (3,672 `@Test` methods). On 2026-10-11 six read-only audits covered rules/json/cards, ai/sim/roster/profile/faces, host/net/dedicated/tournament, render/audio/tools, app, and the build/docs/test infrastructure. They checked findings with CodeGraph and grep, and the main ones were checked again by hand.

The language level is already modern. Main code has 866 records, 645 unnamed `_` variables, 55 sealed types, about 1,560 arrow-switch cases and no `Collectors.toList()`. Every type-level `[Link]` in the `///` doc comments resolves to a type. JDK 25 modernisation is therefore spot work. The debt is elsewhere:

- **God classes:** EffectResolver (2,308 lines), FlowScreen (1,521), MatchScreen (1,363), GameState (1,345), BoardScene (923), LobbyServer (618).
- **Duplicated logic across modules:** Series rules, Elo, SplitMix64, the headless game loop, data-file lookup, picture IO.
- **Duplicated test helpers**, and **slow or fragile tests**.
- **Docs that keep history in present-tense text:** STATUS.md is 1,479 lines and 251 KB; the README's module rows are 3–11 KB each; there are about 120 files of "M2 slice N" history in code docs.
- A handful of **real defects** found along the way.

## Decision

Refactor in eight phases, cheapest and safest first. Every phase keeps `./gradlew build` green, including `checkImports`, and adds or moves tests with the code.

The rules for documentation from now on:

- A `///` comment describes the code as it is. History (milestones, slices, calibration runs) lives in ADRs and git.
- "For now", "until Mx" and "(slice N)" are allowed only when they name a still-open item in STATUS "Next".

### Phase 0: defects and hygiene (S)

Defects found by the audit:

| # | Where | Defect | Fix |
|---|-------|--------|-----|
| D1 | `rules/effect/Effect.java:345,1007` and `:356,1022` | `stableHash` tag 68 is used by both `TurnEndTimers` and `ChangeBasePower`; tag 69 by both `TurnEndUnits` and `Flip`. They are kept apart only by their arity. | Give them new unique tags. Add a test that every `Effect` permit has its own tag. |
| D2 | `tools/**/*Config.java` (Grabber, CardImport, Vfx, Coverage, Cues) | Five copies of the data-file lookup check the env var before `-Dtavern.data`. `DataFile.locate` checks the property first. | `Args.dataFile(...)` delegates to `DataFile`. |
| D3 | `tournament/.../TournamentController.failures()` | A crashed Series between Characters is quietly awarded to side A. Only tests read `failures()`. | Surface it in `CupResult`/the Run, and log it. |
| D4 | `render/scene/BoardScene.java:411,443,448,453` | `lights/ribbons/decals/waves` each rebuild `positions(now())`, so the layout is computed 4+ times per frame. | Compute `now` and the positions once per frame. |
| D5 | `build.gradle.kts:62-89` | Art/asset directories reach tests only as absolute-path system properties. With build caching on, changing the art can serve stale test results. | Declare them as `@InputDirectory` with `PathSensitivity.NONE`, only in the modules that read them. |
| D6 | `tools/.../PremiumBake.java:201` | Writes PNGs without `PngFiles.write`'s atomic `.part` move. | Use `PngFiles.write`. |
| D7 | `net/.../ControlServer` | Unverified: a finished lobby may hold a `maxGames` slot until it is closed explicitly. | Write a test; fix if confirmed. |
| D8 | `rules/state/GameState.java:55` | Unverified: the doc says the hash covers every field, but `startingCards` is not hashed. | Hash it, or document why it is left out. |

Hygiene:

- `git rm --cached` `.idea/claudeCodeTabState.xml` and `.idea/gradle.xml`, and ignore both.
- The root build applies `java` and writes an empty jar. Use `base` instead.
- Remove the unused `testFixtures(:rules)` dependencies from net, profile and tournament, and the redundant `net:testImplementation(:cards)`.
- Rename `docs/compass_artifact_wf-….md` to `docs/research/client-rules-sweep-2026-10-05.md`.
- The untracked `docs/run/` and `docs/roster/`: the audit found `docs/run` equal to `docs/calibration/2026-10-11` plus checkpoints, and `docs/roster` a copy from before ADR 0203. After the owner confirms, delete both and ignore them.
- Delete the empty untracked packages `tools/**/atlas/manifest`, `tools/**/geom` and `tools/test/**/grabber/output`.

### Phase 1: tests: retire, de-flake, share, tag (S–M)

**Retire or rewrite:**

- `roster/M10ExitTest`: the band test has been `@Disabled` since the third run, and its doc names twelve Characters that will go stale. Replace it with a `:sim` `calibrate check` command that prints outliers. The second test is covered by `InstalledCalibrationTest`.
- `roster/build/CoverageTest:38`: disabled until an expansion "slice 4b" that has no ADR. Track it in STATUS Next and remove the test.
- `sim/CalibrationTest:44`: `assertEquals(1213, zyvik)` pins live calibration data. Delete it.
- `tournament/M12ExitTest` (191 s, 85 % of the module's test time): it searches 40 seeds starting at 13,851,445 for scenario 3. Use a fixed setup or a stub field instead. Move `session/playSeries/unboundAndPot` into a `RunFixtures` class shared with `RunSessionTest`. Drop `aWholeModernCupRunsHeadless`, which overlaps `RunSessionTest:242`.
- Remove tests that are trivial or covered elsewhere:
  - `Fnv1a64Test.orderMatters`, covered by `Hash64Test:46`
  - `GameStateTest.opponentIsTheOtherPlayer`
  - `BoardRendererGpuTest.theRendererBringsItsOwnDepthAtEveryQuality`, which tests a constant
  - the probes that repeat a golden: statuses, weather, msaa (check each first)
  - `MatchScreenTest:1135`, which asserts the absence of the "match-actions" panel removed by ADR 0125

**Make fragile tests deterministic:**

- `HostThread` gets an injectable scheduler and cancellable `later` handles. This replaces the three generation counters (LobbyServer `deckRound`, SeriesHost `choice`, MatchTable `absence`) and the 80–300 ms real-time timers in Timer/NoShow/Reconnect/SeriesHost/LobbyServer tests.
- Replace the fixed sleeps that assert something did not happen (`LobbyServerTest:126`, `CupHostTest:226`) with a round-trip barrier.
- Replace the hand-rolled `sleep(10/20)` polling loops with one `Eventually` helper.
- Give `BoardSceneTest` (8 sites), `LabScreenTest:96` and `PlayerDecoderTest:40` an injected clock.
- Make `TournamentFlowTest.awaitHub` wait on a completion signal.
- Make `MatchScreenTest`'s 23 fixed `advance(8s)` calls advance until the screen is no longer busy.

**Make brittle assertions robust:**

- `VfxRunTest:56,97`: exact moment counts.
- `PresenterTest:65`: hard-coded `MOVE = 0.38`.
- `SpringTest`: 3 of 4 tests use the 220/22 spring that ADR 0079 retired.

**Shared fixtures (`java-test-fixtures`):**

- **rules:** an `EngineHarness` in place of `apply + InvariantChecker` (29 copies) and `resolve` (14 copies).
- **cards:** `Harness` gains `instancesOf` (10 copies), `row` (10), `power` (8), `powers`/`cardIds` (5 each) and `answerFirst`.
- **host:** gets testFixtures. `PassivePlayer` is identical in host and net; `WaitingPlayer` is nearly identical. Rename net's fixture `SeriesPlayer`, which clashes with `tournament.play.SeriesPlayer`.
- **render:** a JUnit `@GpuTest` extension with a parameter resolver, replacing 6 copied `OffscreenGpu.open` blocks and 44 `assumeTrue(gpu != null)` calls. Also a pixel helper for `red/blue/luminance`, copied 7 times.
- **ai and sim:** one `play(seed, agent0, agent1)` (4 copies) and one host-and-replay-hash loop (3 copies).
- **app:**
  - a `UiSession` fixture that absorbs `ControlProbe` and the 21 copies of `Offscreen.of(..).stylesheets(..).fonts(..)`;
  - `FlowScreens`/`MatchScreens` test builders, which let main drop the 10 telescoping record constructors that only tests use;
  - `MatchFixture.finish`, copied in M9/M11/WatchedMatch tests.
- **app and tools:** one copy of `logback-test.xml` and `LoggingConfigurationTest`, which are byte-identical in both.

**Split giant test classes:**

- `MatchScreenTest` (33 tests) into Input, Menu, Panels, Turn and Banter.
- `FlowScreenTest` (36 tests) by page.
- The three 800–900-line `*BaseSetCardsTest` classes into specials, golds and bronzes, using `@ParameterizedTest` where a test builds several `given.build()` variants (23 files). There is only one parameterized test file in cards today.

**Tags:**

- Add JUnit tags `slow`, `gpu` and `data`. `test` excludes `slow`; new `slowTest` and `gpuTest` tasks run them, and `check` runs everything.
- Tag `slow`: `M12ExitTest`, `BatchRunnerTest` (75 s, about 5,200 fuzz matches; also cut it to about 20 matches per set), `PremiumBakeTest` (29 s; also give it smaller art or a stub aligner), `DeckSearchTest`, and `M9/M11ExitTest`.
- Tag `data` on the 52 test files that need the repo-root `data.json`, or move them to the `FixtureDump`.
- Fail the build on a new `@Disabled` that has no STATUS item.

### Phase 2: stale documentation and docs (S–M)

**Wrong statements to fix** (about 35 found; a sweep will find more):

- **rules:**
  - `Action.java:15-16,53`: says UseLeader is "not legal yet"; it is legal (Engine:197).
  - `Action.java:28`: PlayCard is not "units only"; artifacts are played too.
  - `Trigger.java:15` and `CardScript.java:36`: summoning is not only from the deck.
  - `QueuedEffect.java:5`, `Engine.java:96`, `CardScripts.java:14` and `Event.java:22`: M1/M2 wording.
- **cards:**
  - `ScriptRegistry.java:128-132`: "three factions' Crimson Curse".
  - 26 class headers that say "unscripted … cards".
- **ai, sim, roster:**
  - `PassAtLead:11`, `Dossier:20`, `StrengthTier:12,67`: "until M10/M14".
  - `Tier:7` and `RandomAgent:12`: "the M1 opponent".
  - Calibration history in `Ladder:11-25`, `Brackets:11`, `ScriptedDecks:19` and `DeckSet:16-61`.
- **net and tournament:**
  - `RunCodec:60,63`: says schema 2, and the example shows `"schema": 1`; the code has `SCHEMA = 3`.
  - `SeriesView:10`: since protocol 6, `you` is the Series side.
  - `MultiplayerRules:11`: "slice 4" is now 4b.
  - The doc on the 7-argument `GameSetup` constructor.
  - `LobbyServer.Builder.seed:554`.
- **app:**
  - `TavernApp:121`: the old menu and the tier-1 default.
  - `Msg:3` and `Texts:25`: say "HUD, log, signs" only.
  - `Settings:12`: "until the Record keeps them (M9)".
  - `MatchSession:110`: the selected deck, replaced by the deck library of ADR 0190.
  - `MatchConfig.tier1` and `GameOptions:28`: the default is LOOKAHEAD, not tier 1.
  - `hud/Command:7`: "a button of the HUD".
- **audio and tools:**
  - `audio/build.gradle.kts:5` and `CueMap:8`: describe a mixer and playback that do not exist.
  - `ToolsMain:29`: card-import only reports now.
  - `BoardRenderer:69` and `BoardLayout:18`: "Spike A", "blockout".
  - `STATUS.md:68`: `tools.atlas.manifest` has moved to `faces`.

**History-tense noise:** remove the M-milestone and slice history from about 120 main and test doc comments. Examples: the 50 main files citing "M2 slice/batch", and the dated changelog in `ReplayRunnerTest:25-51`.

**Project docs:**

- **STATUS.md:**
  - Cut it to a milestone table, "Next", the test count and links. The ~1,000 "Done" bullets are covered by the ADRs and git.
  - Move "Findings from the dump" to `docs/findings.md`.
  - Move the batch reference numbers into their ADRs.
  - Cap the "Last updated" line at one sentence.
- **README:**
  - One sentence per module row.
  - Correct line 3: Characters and tournaments are done, not "planned".
  - Keep the run-argument reference in `docs/render.md` only.
- **ADRs:**
  - Add `docs/adr/README.md`, an index generated from the Status lines.
  - Add `Amended by`/`Superseded by` back-links to the 16 of 18 amended ADRs that lack them, and mark 0049/0053 and 0056/0066.
  - Normalise the Status lines, for example 0107's, which keeps growing.
  - Add an amendment note to ADR 0001: third-party dependencies since 0039, `:meta` never created, 16 modules.
- **goldberry-issues.md:** 33 of 34 issues are fixed. Keep the open one and the version; move the fixed ones to an archive section.
- **grabber.md:** document `--user-agent`.

### Phase 3: dead and test-only code (S)

All items below were grep-verified. CodeGraph caller queries are unreliable for Java here.

**Delete:**

- `rules`: `Pcg32.nextBoolean`, `EffectContext.CREATE_OFFERS` (an alias).
- `ai`, `profile`: `Persona.withClasses`, `MemoryKey.ANSWER_KEPT`/`TRAP_TRIGGERS` (never recorded).
- `tournament`, `net`:
  - no callers: `SeriesPlayer.withLineups`, `GameSetup.withTimers`, `GameSetup.DECK_TIMERS`, `LobbyClient.latest`, `MatchServer.GRACE` (duplicates `MatchTable.GRACE`);
  - test-only: the protocol-5 seven-argument `GameSetup` constructor and the compatibility constructors of `ModernSeries`, `ModernLineups`, `FinishedCup` and `CurrentCup`.
- `app`:
  - 9 unused `Msg` keys: `SETTINGS_ON/OFF`, `DECKS_EDIT`, `BUILDER_LEADER`, `TOURNAMENT_MODE`, `STAKES_ON`, `SERIES_PLAY`, plus `EFFECT_STATUS`/`FREE_CHOICE`, which only `TextsTest` uses;
  - `FlowController.withSearch`;
  - the CSS rules `.home-good` and `.settings-choices`.

**Make private:**

- `EffectResolver.graces` and both `destroy` methods.
- The constants used only in their own file: `Abilities.ROW_EFFECT_STEP`, `CardScript.MAX_GRACES`, `Pcg32.DEFAULT_STREAM`, `Fnv1a64.OFFSET_BASIS`, `ExclusionRules.EXCLUDED_KEYWORDS`.

**Test-only public API:** move it to the test fixtures (Phase 1), or delete it if the test only exists for it:

- rules: `ScriptTable.dense`, `DeckRules.withAllowance`, `CardDef.withImplemented`
- profile and roster: `Coverage.uncovered`, `Dossier.preferredRow` (the recorded `ROW_PREFERENCE` is never read), `Record.withoutDossiers`, `Profile.withDecks/withCollection`, `CardQuery.withFactions/withOwnedOnly`, `Opened.intact`
- ai: `SearchAgent.Settings.withConduct`, and Persona's no-Budget path
- app: `MatchConfig.withTier`, `MatchController.aiThinking`, `FaceCache.isReady/hasFailed`, `FaceComposer.hasNumberFont`, `BanterBook.voiceNames`, `FlowScreen.freeDeckId`, `FREE_NEW_DECK`
- render: `BoardScene.animating`, `BoardRenderer.boardsShown`, `SlotTable.keyOf`, `Mat4.rotationY/Z`, the six `Quality.with*`, `StreamProfile.ART_ASPECT`

**Owner decisions (listed under Open questions):**

- the M0 Spike A cluster (`spike/*`, `demo/*`, `BoardView`/`BoardHud`/`BoardStatus`, `board.css`; about 620 main and 415 test lines, reachable only via `--spike`)
- `tools vfx --draft` (1,090 lines; every faction is at todo 0)
- the `probe-media` CLI (about 500 lines, Spike C)
- `card-import` (only a report, per ADR 0017)
- `profile.browse.Catalogue` (the M7 browser, only tests use it)
- `MatchServer`/`MatchClient` (only tests use them today)

### Phase 4: build logic (M)

- Add a `build-logic` included build with convention plugins:
  - `tavern.java-library`: toolchain, JUnit, tags, `checkImports` as a cacheable task with an output marker;
  - `tavern.native-app`: the OS/arch natives block copied in app, render and tools, plus `--enable-native-access`;
  - `tavern.goldberry`;
  - `tavern.data-tests`: `data.json`, assets and art as declared inputs, only in modules that read them (fixes D5);
  - `tavern.calibration-bundle`: the ~120 inline lines of `sim/build.gradle.kts`, with the `batchJvmArgs` parsing deduplicated;
  - `tavern.shaders`: the `CompileShaders` class from `render/build.gradle.kts`.
- Add `gradle/libs.versions.toml` for JUnit (now hard-coded `junit-bom:6.0.0`), slf4j, logback and the pinned goldberry snapshot.

### Phase 5: one home for shared logic (S–M each)

| Shared piece | Copies today | New home |
|---|---|---|
| SplitMix64 | roster `Seeds`, ai `RandomTargets`, tournament `MatchSeeds` | `rules.random.SplitMix` next to `Pcg32` |
| Elo expected score and Elo from a score | `Rating`, `RemoteScore`, `DeckBench`, `Probe`, `CalibrationMain` | `roster.rating.Elo` |
| Tier band check | `Bands` (T5 open-ended) vs `M10ExitTest` (`tier.high()`) | `StrengthTier.contains/outside` |
| Headless game loop | `Trials` (5,000 cap, crash = 0.5) vs `RoundRobin` (10,000 cap, reports) | one `HeadlessMatch.play` |
| Neutral stand-in Persona | `StandIn`, `NeutralProfile` | one `NeutralProfile` in roster |
| Waiting on a future and unwrapping `ExecutionException` | `GameScheduler`, `Trials`, `DeckSearch` | a helper next to the pools |
| Series rules (bans, Match winner, Match Score, agent seeds) | `SeriesHost`, `SeriesPlayer`, `RunSession`, `SeriesPoints` | `tournament.series.SeriesRules`/`MatchScoring`, `MatchSeeds.agent(seed, seat)` |
| Cup seeding, knockout sizes, Character draw by Tier | `CupHost.seeded/KNOCKOUTS`, `GameSetup.KNOCKOUT_FIELDS`, `LobbyServer.characters` | `tournament.cup.Field` |
| Enum ↔ kebab word | about 12 sites (`ProfileCodec`, `DeckFile`, `RunCodec`, `MemoryKey`, `Plan`, `Mask` …) | `json.Words` |
| Bundled JSON resource | `ColorTokens`, `MotionTokens`, `CueMap` | `JsonReader.resource(Class, name)` |
| Tools: data file, `--pool` choice, `dump` default, picture IO, card face, media probe | 5 configs, 4 picture readers | `tools.common` (`Args.dataFile/choice/dump`, `PngFiles`, `CardFace`, probing) |
| Board neighbours | `Board.adjacent/rightOf`, EffectResolver ×3, `SkelligeCrimsonCurse.leftOf` | `Board.leftOf` plus an index helper |
| Card statuses | `bleeding` ×4 (the Skellige one differs), `frostTurns` ×2 | `cards.script.common.Statuses` |
| `common` depending on `neutral` | `Conditions:13-14` | move the constants into `common` |
| Script class list | `ScriptRegistry:133-177` and `ScriptRegistryTest.SOURCES` | one `ScriptSources` in main |
| GPU resource ownership | `own()/keep()`/reverse close ×9, power-of-two growth ×3 | `render.gpu.GpuOwner`, `GrowableVertexBuffer`, `VertexStreamPass` |
| Video reveal, portrait cache | FlowScreen ×2, MatchScreen | `app.premium.VideoReveal`, a shared portrait LRU |
| UI construction | `"home-title"` ×10, about 140 class literals | `app.widget.Ui` factory plus `Css` constants |

### Phase 6: god classes (L, one ADR each, in this order)

1. **`EffectResolver`** becomes a facade over package-private `CombatOps`, `ZoneOps`, `ChoiceOps`, `ReactionDispatcher`, `BoardLifecycle` and `RowEffects`. The sealed `resolve` switch stays and delegates.
2. **Scripts get a read-only `GameView`** from `EffectContext.state()`: 1,023 call sites, and nothing enforces read-only today. `GameState` is then split into column stores (`InstanceColumns`, `PlayerTable`, `TurnState`, `Zones`), each with its own `copy()` and `hash()`. Today every field is listed three times by hand (constructor, copy constructor, `hashInto`).
3. **`CardScript`'s 11 `Optional<Ability>` components** become an `EnumMap<Trigger, Ability>`. `RuleSet` (17 positional arguments) gets withers. `QueuedEffect` is dropped (only `Effect` implements it), and `definitionsMemo` gets a type.
4. **`BoardScene`** keeps a facade over `CardMotion`, `EffectPlayback`, `SceneInput` and `ScenePicker`. `BoardRenderer.render` (144 lines) is split into upload, shadow and scene passes.
5. **`FlowScreen`** gets the `app.flow.page` package (`MainPages`, `LoadPage`, `TournamentPages`, `BuilderPage`, `FreePlayPage`) and `FlowIds`. **`MatchScreen`** gets `BoardPointer`, `MatchKeys`, `TimelinePlayer` and `FaceRequests`.
6. **`TavernApp`** becomes a composition root:
   - `AssetLocator` for the six copied try/log locators;
   - `MatchFactory`;
   - a small `Lazy<T>` for the five `AtomicReference` memos (`StableValue` is preview, so it is not used);
   - a sealed `MatchKind {Free, Random, Tournament, Watch}` in place of `MatchStart`'s three exclusive Optionals.
7. **`LobbyServer`** is split into `LobbyGathering`, `DeckPhase`, `GameLauncher` and `LobbyViews`, with a shared `Endpoint` record for the three server builders. **`SeriesHost`** keys its state by `Side` (an `EnumMap`) instead of `int[]` and `1 - i`.
8. **`TreeSearch`** becomes `RootChoice`, `Tree`, `Descent` and a `Risk` value type. **`CalibrationMain.main`** (146 lines) becomes a sealed `Command`, one record per subcommand. `DeckSet`'s two 23-arm switches become data. **`EffectLibrary.of`** (a 161-line switch) gets one method per class.

JDK 25 spot fixes, folded into whichever phase touches the file:

- pattern switches in place of the `instanceof` chains at `Presenter:199`, `FlowScreen:480,484`, `Engine:803,814`, `CharacterProfile:194`, `FetchResult.available` and `Cup`/`RunCodec`/`PlayerSeries`/`TournamentController` (`Entrant.Seated` downcasts);
- `_` for unused catch parameters (about 8 sites);
- `Math.clamp` at `Ribbons:74`;
- `toList()` at `CardEffects:125`;
- `unmodifiableSequencedMap` at `ScriptRegistry:126`;
- a flexible constructor body at `BatchRunner:84`;
- `EnumSet` constants for the `Reaction` sets at `EffectResolver:498,536`.

Not adopted:

- `StableValue`, structured concurrency and primitive patterns: preview in 25.
- `ScopedValue`: there is no `ThreadLocal` to replace.
- Gatherers: no natural fit was found.
- `.formatted()` in place of `String.format(Locale.ROOT, …)`: it would drop the locale.

### Phase 7: wire and save codecs (L, protocol 7)

- `WireCodec`'s three parallel if-chains (write, read, check) become one cached sealed `Shape` tree with one switch per operation.
- The wire records use `Side` and a `Pair<T>` instead of `List` pairs and 0/1 `Optional<Integer>`. `CupSeries` carries a `SeriesOutcome` instead of 10 flat fields.
- `WireCodec` and `Adapter` move to `:json` with an enum-naming option. `RunCodec` (443 hand-written lines) is then written as adapters plus schema migration, so existing saves still read.

### Phase 8: card file layout (L, last)

- Reorganise the batch-named Neutral, Northern Realms and Nilfgaard files (`*KeywordCards`, `*StandardCards`, `*UtilityCards`, `*ProgressCards`, `*InfusedCards`) by card set, as the later factions are.
- Add builder sugar `deployTarget`/`orderTarget` for the 254 copies of `deploy(ctx -> ctx.choose(1)).choice(1, …)` and the 149 order equivalents.
- Consider making `Action.Choose` hold a single index: it always holds one, and there are 106 call sites.

## Consequences

- Phases 0–3 are low risk and quick, and pay off immediately:
  - the defects D1–D6 are fixed;
  - the default `test` run loses about 5 minutes (M12ExitTest, BatchRunnerTest, PremiumBakeTest);
  - flaky timing goes away;
  - STATUS.md, the README and the code docs describe the present.
- Phases 4–5 remove duplicated code, and with it the places where copies have already drifted apart: D2, the T5 band, the Trials and RoundRobin caps.
- Phases 6–8 are large. Each needs its own ADR and must keep the replay hashes (`GameState` hash, `stableHash`) and the save files' readability unchanged. Phase 7 is a protocol bump.
- The roster's calibration is unaffected if Phase 5 keeps the game loop's cap and seeds identical. Otherwise, the new numbers wait for the owner's next run ([calibration runs elsewhere](0203-the-third-calibrations-outsiders.md)).

## Open questions for the owner

Answered on 2026-10-18 ([ADR 0213](0213-refactoring-phase-3-dead-and-test-only-code.md)): 1 done by the owner; 2, 3 and 4 yes; 5 keep them; 6 yes; 7 no; 8 yes, with phase 5.

1. Delete `docs/run/` and `docs/roster/`, the untracked calibration delivery that `docs/calibration/2026-10-11` already holds?
2. Delete the M0 Spike A/demo cluster (`--spike`), or move it to tools?
3. Retire `vfx --draft`, the `probe-media` CLI and `card-import`'s file outputs?
4. Delete `profile.browse.Catalogue`?
5. Keep `MatchServer`/`MatchClient` for slice 5, or move them to testFixtures?
6. `:audio` only feeds the `cues` tool; there is no playback. Keep it as it is?
7. Keep artwork used as reference in local folders.
8. Split `Msg` (484 constants) into per-area enums under a sealed interface? Low priority.
