# ADR 0208 — Refactoring phase 1a: retired and rewritten tests, robust assertions, tags

Status: Accepted (2026-10-18). Slice 1a of phase 1 of [ADR 0204](0204-global-refactoring-plan.md). Amended by [ADR 0220](0220-refactoring-phase-5b-the-series-rules-and-the-cups-field.md): `M12ExitTest`'s scenario 3 plays one seed on agents the test chooses and is no longer `slow`.

## Context

Phase 1 of ADR 0204 is about the tests: retire, de-flake, share and tag them. It is too large for one commit, so it is split in four slices:

- **1a**, this ADR: retire and rewrite tests, make brittle assertions robust, add the tags;
- **1b**: deterministic timing (an injectable `HostThread` scheduler, one `Eventually` helper, injected clocks);
- **1c**: shared test fixtures;
- **1d**: split the giant test classes.

## Decision

### Retired and rewritten

- **`M10ExitTest` is gone; `calibrate check` replaces it.** The band test had been `@Disabled` since the third calibration, and its reason named Characters that went stale with every run. Whether the Characters sit in their bands depends on the owner's runs, not on the code. `./gradlew :sim:calibrate --args=check` now prints the exit criterion's findings and exits with 1 when it misses: Characters not measured, Characters outside their band (`Bands.outside`, so T5 is open at the top as in the tuning), decks without a strength or card ratings, and fewer than 40 games a pair. `CalibrationCheck` does the work and `CalibrationCheckTest` tests it on calibrations made up for the test. The code-side half of the old test (every Character measured, every deck rated, 40 games a pair) moved to `InstalledCalibrationTest`.
- **`CoverageTest`'s disabled test is gone.** It waited for expansion slice 4b, the Masters and the grand master, which STATUS Next already lists; the check is written into that item.
- **`CalibrationTest` no longer pins zyvik's installed Elo**, which moved with every calibration.
- **`M12ExitTest`** no longer runs `aWholeModernCupRunsHeadless`. `RunSessionTest`'s Modern Cup with Stakes covers it. The Run helpers both classes copied (`session`, the store, `unboundAndPot`) are in `RunFixtures`. Scenario 3 still walks Run seeds. A stub field would make it deterministic, but it needs a way to give the Characters' Series agents chosen by the test, through `RunServices`, `SeriesPlayer` and `TournamentController`. Phase 5's single headless game loop (`HeadlessMatch.play`) brings that way, so the stub waits for it. Until then the class is tagged `slow`.
- **Trivial or duplicated tests removed:** `Fnv1a64Test.orderMatters` (`Hash64Test.orderAndValuesMatter` covers it), `GameStateTest.opponentIsTheOtherPlayer`, `BoardRendererGpuTest.theRendererBringsItsOwnDepthAtEveryQuality` (it tested a constant), and `MatchScreenTest`'s check that the panel ADR 0125 removed is absent.
- **The GPU probes stay.** The audit asked whether the statuses, weather and MSAA probes repeat their goldens. They do not. Each names what it guards (the poison's green film, the veil's violet edge, MSAA's in-between shades), and `-Ptavern.golden.update` rewrites every golden at once. A golden updated without a close look would let a regression through; the probe would not.

### Robust assertions

- `VfxRunTest` read exact moment counts (`1620 moments: own 818, class 802`, `Todo (124)`). It now checks the relations: no todo, every moment own or class, and every moment of the pool but one todo. These hold whatever the pool grows to.
- `PresenterTest` takes a card's move from the motion tokens instead of the literal `0.38`.
- `SpringTest` tests the game's spring as the motion tokens make it. Only the test of an underdamped spring keeps 220/22, the spring ADR 0079 retired, because that test is about a spring that overshoots.
- `BatchRunnerTest`'s 19 per-set tests are one `@ParameterizedTest` over the deck sets. Each set plays 200 random matches and then 4 matches of tier 1 against itself, instead of 10; the starters play 8, instead of 20. Tier 1's search is what costs.
- `LoadingScreenTest` slept 300 ms for a 50 ms limit and then drew one frame. It failed twice in this work's runs. It now draws frames until the menu shows, for at most 5 s. Slice 1b injects the clock.

### Tags

- **`slow`** (over about 20 s each): `M12ExitTest`, `BatchRunnerTest`, `DeckSearchTest`, `CharactersPlayTest`, `PremiumBakeTest`, `M9ExitTest`, `M11ExitTest`, `ModernLineupsTest`. `test` leaves them out, and `slowTest` runs only them. `check`, and so `build`, runs both. `PremiumBakeTest` keeps its full-size art: `ArtAligner` is tuned to the real proportions, and `ArtAlignerTest` covers it.
- **`gpu`**: the seven classes that open `OffscreenGpu`. `gpuTest` runs only them.
- **`data`**: the 189 classes that need `data.json`. They were found by running every test with `TAVERN_DATA` naming a missing file, and keeping the classes that failed for that reason. `-Ptavern.withoutData` leaves them out of every test task, and the rest then passes without the dump.

### Disabled tests

`checkDisabled`, part of `check`, fails when a `@Disabled` test does not name an ADR that STATUS.md's Next names. No test is disabled today.

## Consequences

- `./gradlew test` skips about 9 minutes of test time (less on the clock: modules run in parallel). `./gradlew build` still runs everything.
- The owner's next calibration install ends with `calibrate check` instead of enabling a test.
- 1b–1d follow, then phase 2.
