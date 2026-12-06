# Gwent agent guide

## CodeGraph

When `.codegraph/` exists at the repository root, use `codegraph_explore` before searching or reading indexed code. Name the files or symbols you need, and check callers and tests before editing. The shell fallback is `codegraph explore "<query>"`. Use ordinary file reads for docs and configuration the index does not cover. Skip CodeGraph in checkouts without an index.

## Project handoff

- Start with [Status and Next](docs/STATUS.md#next), then read the current slice’s ADR and the relevant part of [game flow](docs/game-flow.md). The [project plan](docs/design/gwent-clone-plan.md) defines milestone exits. [README](README.md) lists the modules and commands.
- Claude’s implementation is on `main` through M13 slice 4c ([ADR 0232](docs/adr/0232-m13-slice-4c-pause-save-and-load.md)). Hosted Cups can pause, save and load. Scenario 5 has headless coverage. The next coding slice carries Holdings into a hosted Run’s next Cup and rebuilds Lineups. The fifth calibration is a separate owner-run task.
- Preserve unrelated edits and staged files. When committing, use explicit paths and one buildable commit per ADR. Make routine card, deck and slice decisions within the agreed plan and record the rationale in the ADR.

## Working in the repository

- Use Java 25 with stable language and library features. Organize code in feature packages, put imports in the import section, and reuse the existing module boundaries and Gradle convention plugins in `build-logic`. `checkImports` enforces the import style.
- Keep rules and replay behavior deterministic. The gwent.one dump is authoritative for card stats and text. Card scripts read `GameView` through `EffectContext`. The app and network clients play from the host’s seat-specific views. Register card scripts in `ScriptSources.ALL` and preserve its order.
- Add unit tests for changes. Reuse shared fixtures such as `EngineHarness`, `ManualClock`, `UiSession` and `@GpuTest`. Drive pointer, hover and drag regressions through the match screen’s router and render frames between event batches, including several moves per frame. When checking lobby tests after loading a save, match the new lobby and phase or use a fresh player fixture.
- Document decisions in `docs/adr/` and keep the README and the short milestone summary in [Status](docs/STATUS.md) current. Add a backlink when an ADR updates another, then run `./gradlew adrIndex`. A `@Disabled` test must cite an ADR listed under Status’s Next.

## Goldberry and calibration

- Keep the Goldberry version in `gradle/libs.versions.toml`. For an upgrade, check the release notes and reported gaps, run the media and GPU tests, and compare offscreen pages when layout or paint behavior changes. Record toolkit gaps in [Goldberry issues](docs/goldberry-issues.md) for an upstream fix.
- The owner runs full calibration on a separate Windows machine using `:sim:calibrationZip`. When the results return, install the Character budgets and `calibration.json` together, retain the run record under `docs/calibration/`, and check `./gradlew -q :sim:calibrate --args=check`.
