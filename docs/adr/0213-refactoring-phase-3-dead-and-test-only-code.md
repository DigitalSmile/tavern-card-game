# ADR 0213 — Refactoring phase 3: dead and test-only code

Status: Accepted (2026-10-18). Phase 3 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0212](0212-refactoring-phase-2-the-documentation.md). Amends ADR 0204: its open questions are answered.

## Context

ADR 0204 listed code that nothing in the game calls: members without callers, members only tests call, and public members used only in their own file. Six larger pieces waited for the owner. On 2026-10-18 the owner answered ADR 0204's eight open questions:

1. `docs/run/` and `docs/roster/`: removed by the owner.
2. The M0 Spike A cluster: delete it.
3. `vfx --draft`, the `probe-media` CLI and `card-import`'s file outputs: retire them.
4. `profile.browse.Catalogue`: delete it.
5. `MatchServer`/`MatchClient`: keep them for multiplayer slice 5.
6. `:audio`: keep it as it is.
7. Keep reference artwork with the local pack.
8. Split `Msg` into enums per area: yes, with phase 5's UI work.

## Decision

Each item was checked with grep over main, test and test-fixture code of every module before it changed. The change is 175 files: 2,728 lines of main code and 1,210 of test code are gone, net.

### Deleted

- **rules:** `Pcg32.nextBoolean`; `EffectContext.CREATE_OFFERS`, an alias of `GameState.DEFAULT_CREATE_OFFERS`.
- **ai:** `Persona.withClasses`; `SearchAgent.Settings.withConduct` (its one test builds the record itself).
- **Persona's path without a Budget.** A Persona's `budget` is a `Budget`, not an `Optional`. `Persona.NEUTRAL`, the three- and five-argument constructors and `settings(LookaheadAgent.Settings)` are gone, and `agent()` always builds a `SearchAgent`. Every Persona in main code already had a Budget, so play is the same. Tests take a Persona from the ai fixture `Personas`, whose default Budget is small.
- **profile:**
  - `Catalogue` with `CollectionCard`, and `CardQuery`'s `factions` and `ownedOnly` components, which only the Catalogue set;
  - `Profile.withDecks/withCollection`, `Record.withoutDossiers`, `Opened.intact`; `DeckRules.withAllowance` (rules).
- **roster:**
  - `Coverage` (its `uncovered` is `CoverageTest`'s own helper, the check slice 4b names);
  - `Dossier.preferredRow` and the recording behind it: the `rowPreference` component, `Observation.rows` and `MatchReader`'s row count. `ROW_PREFERENCE` records nothing now. An older profile's `rowPreference` member is ignored on reading, which `DossierTest` checks.
- **tournament and net:**
  - without callers: `SeriesPlayer.withLineups`, `GameSetup.withTimers` and `DECK_TIMERS`, `LobbyClient.latest` with its field, `MatchServer.GRACE` (its links name `MatchTable.GRACE`);
  - only tests used them: `GameSetup`'s seven-argument constructor and the short constructors of `ModernSeries`, `ModernLineups`, `FinishedCup` and `CurrentCup`. `RunCodec` already built the canonical ones, so saves and the wire are unchanged.
- **The Spike A cluster** (`--spike`): `app.spike` (`SpikeA`, `SpikeOptions`, `SpikeReport`), `app.demo` (`CardLabel`, `DemoBoard`, `FactionTints`), `BoardView`, `BoardHud`, `BoardStatus`, `board.css`, their 20 tests and the option. What only the spike's report read went with it: `RenderSample` and `BoardRenderer`'s frame listener, with its two-argument constructor.
- **app:**
  - 9 `Msg` keys, with their English and Russian texts: `SETTINGS_ON/OFF`, `DECKS_EDIT`, `BUILDER_LEADER`, `TOURNAMENT_MODE`, `STAKES_ON`, `SERIES_PLAY`, `EFFECT_STATUS`, `FREE_CHOICE`;
  - `FlowController.withSearch` and the field it set (the services take `SearchSettings.STANDARD`);
  - `MatchConfig.withTier`; `FlowScreen.FREE_NEW_DECK` and `freeDeckId`, now `FlowScreenTestBase`'s;
  - the CSS rules `.home-good` and `.settings-choices`.
- **render:** `Mat4.rotationY/Z`; six of `Quality`'s seven `with*`. `withSamples` stays, because `GameOptions` uses it. The four that `BoardRendererGpuTest` turns off are in the render fixture `Qualities`.
- **tools:**
  - `vfx --draft` and `--faction`: the `tools.vfx.draft` package (763 lines) and its tests. The coverage report stays.
  - The `probe-media` command: `MediaProbeConfig`, `MediaProbeRun`, `probe.analysis` and `probe.report`. Also gone are `GoldberryProber.capabilities`, `MediaFacts.playableAsIs` and the facts' `format` fields. `GoldberryProber` and `probe.model` stay, because the premium baker and its stream check read them.
  - `card-import`'s outputs: `--out`, `--grabbed` and `--locales`, with `cards.json`, the string tables and `keywords.json`. `card-import --data` prints its report: cards kept and excluded, the reasons, the top keywords and the scripts' coverage. `scripts/grab-assets.sh` calls it that way.

### Made private or package-private

- Private:
  - `EffectResolver.graces` and both `destroy` methods;
  - `Abilities.ROW_EFFECT_STEP`, `CardScript.MAX_GRACES`, `Pcg32.DEFAULT_STREAM`, `Fnv1a64.OFFSET_BASIS` and `ExclusionRules.EXCLUDED_KEYWORDS`.
- Package-private, because only a test in the same package reads them:
  - rules: `ScriptTable.dense`;
  - app: `MatchController.aiThinking`, `FaceCache.isReady/hasFailed`, `FaceComposer.hasNumberFont`, `BanterBook.voiceNames`;
  - render: `BoardScene.animating`, `BoardRenderer.boardsShown`, `SlotTable.keyOf`;
  - tools: `StreamProfile.ART_ASPECT`.
- Moved to fixtures:
  - `CardDef.withImplemented` is `TestCards.withImplemented` in rules' test fixtures;
  - `ModernLineups`' short form is `ModernFixtures.lineups` in tournament's tests.
- `MatchScreenTurnTest` reads the scene's `settledAt()` in place of `animating()`.

### Kept

- **`MemoryKey.ANSWER_KEPT` and `TRAP_TRIGGERS`.** They are never recorded, but 11 Character files list them, `CharacterFile` parses them, and the Records page names them. They are game-flow's keys, waiting for the search to record them.
- Members that only tests call but that belong to an API still being built, so they stay:
  - `GameSetup.withDeckTimer/withOffFaction/withCharacters` and `LobbyClient.watchSeries`, for multiplayer slice 5;
  - `TimerRules.TURN_CHOICES`;
  - `RunSession.cupOver`;
  - `StakeChoices.cheapest`.
- `MatchServer` and `MatchClient`, as the owner decided.

### Documents

- `docs/render.md` loses `--spike` and its section; Goldberry's switches keep a section of their own.
- `docs/tools/vfx.md` loses the drafter, and `docs/tools/probe-media.md` is deleted.
- The README loses the probe's command, and `grabber.md` loses `card-data/`.
- STATUS names `CoverageTest` as slice 4b's check, and `row-preference` among the keys that are not recorded.

## Consequences

- About 4,000 fewer lines to read and keep compiling. `tavern-tools` has two commands fewer and `card-import` writes nothing.
- The tests went from 3,956 to 3,888. Most of the 68 that are gone are the spike's, the drafter's and the probe's tests, and the rest are tests of deleted members.
- Replay hashes, seeds, saves and the wire are unchanged. The sim's slow tests and the batch replays pass on the same numbers.
- Phase 4, the build logic, follows.
