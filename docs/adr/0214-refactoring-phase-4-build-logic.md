# ADR 0214 — Refactoring phase 4: the build logic in convention plugins and a version catalog

Status: Accepted (2026-10-18). Phase 4 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0213](0213-refactoring-phase-3-dead-and-test-only-code.md). Amends ADR 0026 and ADR 0039: the versions they put in `gradle.properties` are in `gradle/libs.versions.toml`.

## Context

The build logic was spread over the build scripts:

- **The root script** configured every subproject from `subprojects {}` blocks. That covered:
  - the toolchain, the compiler flags and JUnit;
  - the test tags and the system properties of the game's data;
  - the tagged test tasks.

  It also held about 100 lines of the ADR index's code, and `checkImports` and `checkDisabled` as `doLast` blocks. Those two had no outputs, so they were never up to date.
- **The OS and architecture switch** that picks Goldberry's native jars was copied into `app`, `render` and `tools`, and so was `--enable-native-access`.
- **`sim`'s script** held the calibration bundle's 120 lines, with the parsing of `batchJvmArgs` written twice.
- **`render`'s script** held the `CompileShaders` task class.
- **Versions** were written in four places: JUnit's BOM hard-coded three times, and Goldberry's pin, SLF4J and Logback as `gradle.properties` entries.
- **Defect D5** of ADR 0204: the game's data reached tests as absolute-path system properties. ADR 0207 already declared the dump's folders and the art set as inputs of `:app`'s tests.

## Decision

### An included build, `build-logic`

The root settings include it in `pluginManagement`. Its plugins are precompiled Kotlin scripts. Their task classes and rules are Kotlin classes in `tavern.build.*` packages, with unit tests.

| Plugin | What it does | Applied in |
|---|---|---|
| `tavern.java` | Java 25 toolchain, `release 25`, `-Xlint:all -Werror`; JUnit from the catalog; the tags of ADR 0208 (`test` skips `slow`, `slowTest`, `gpuTest`, `-Ptavern.withoutData`); `checkImports` | through the two below |
| `tavern.java-library` | `tavern.java` and `java-library` | the 12 libraries |
| `tavern.application` | `tavern.java` and `application` | app, sim, tools, dedicated |
| `tavern.native` | `--enable-native-access=ALL-UNNAMED` for every test task and the application's JVM | app, render, tools |
| `tavern.goldberry` | Goldberry's BOM, and every `dev.goldberry` module forced to the catalog's pinned build | app, render, tools |
| `tavern.game-data` | the `gameData {}` extension: `data.json`, the dump and the art set, from `TAVERN_DATA`, `TAVERN_ASSETS`, `TAVERN_ART` or the repository; `testsReadPictures()` | the modules whose tests or runs read them (below) |
| `tavern.shaders` | `compileShaders` with the `CompileShaders` task class | render |
| `tavern.calibration-bundle` | `calibrate`, `calibrationModules`, `calibrationRuntime`, `calibrationVersion`, `calibrationBundle`, `calibrationZip`; the `calibrationBundle {}` extension names the roster, the runners and the main class | sim |
| `tavern.repository-checks` | `checkDisabled`, `adrIndex`, `checkAdrIndex` | the root |

Notes on the plugins:

- **`checkImports`** is a task per module now, cacheable, with a marker file as its output. It is up to date while the module's sources are. `./gradlew checkImports` still checks every module, and each module's `check` runs its own. The rule is the same. Its code is `ImportRule`, and `ImportRuleTest` checks it.
- **`checkDisabled` and `checkAdrIndex`** are cacheable tasks with markers too. `adrIndex` is the one task that writes a tracked file. Their rules are `DisabledRule` and `AdrIndex`, and their tests check them.
- **`tavern.game-data` fixes D5.** The paths reach the JVM through a `CommandLineArgumentProvider`. The paths are not inputs; the files are: `data.json`'s content (path-insensitive), and the pictures where `testsReadPictures()` is called (only `:app`, as ADR 0207 found). A cached test result therefore follows what the files hold, not where they lie, and changed pictures rerun the tests.
- **Where `tavern.game-data` is applied:**
  - the modules with tests tagged `data`: cards, profile, roster, host, net, tournament, sim, tools, app and dedicated;
  - the applications' runs, which read the same properties.

  rules, ai, faces, json, render and audio get no properties: none of their tests read the data.
- **`NativeTarget`** holds the platform switch once. Its targets are `linux-x64`, `linux-aarch64`, `macos-aarch64` and `windows-x64`. The modules name the jars as `variantOf(libs.goldberry.natives) { classifier(NativeTarget.current) }`, and FFmpeg as `NativeTarget.ffmpeg`.
- **`JvmFlags`** parses `batchJvmArgs` once, for `batch` and `calibrate`.
- **`CompileShaders`** is unchanged, with `ShaderProfile`, `ShaderHash` and `ShaderTool` split out and tested. The task's output folder is set in render's script.

The root build keeps only three things:

- `group` and `version`;
- the rule that only the game's `run` runs from the root (ADR 0039);
- a `check` that also runs build-logic's tests.

### A version catalog

`gradle/libs.versions.toml` holds Goldberry's pin, JUnit 6.0.0, SLF4J 2.0.19 and Logback 1.6.5, with the libraries the modules use. **Updating Goldberry** (ADR 0026) is now a change of `goldberry` in the catalog. `gradle.properties` keeps only Gradle's own switches: caching, parallel builds and the configuration cache.

### Repositories

The repositories are declared once, in the settings' `dependencyResolutionManagement`, with `FAIL_ON_PROJECT_REPOS`. They are Maven Central and Central's snapshots, the latter only for `dev.goldberry` snapshots. build-logic resolves from the Gradle plugin portal and Central.

## Consequences

- **Same dependencies.** Every module resolves the same set of dependencies at the same versions. This was checked on the runtime and test classpaths of app, tools, render and sim; only the order in which Gradle prints the BOM differs.
- **What reruns.**
  - `checkImports`, `checkDisabled` and `checkAdrIndex` are up to date between unchanged builds.
  - The test tasks reran once, because their inputs are declared differently now.
  - `slowTest` and `gpuTest` in app and render now get `--enable-native-access` as `test` does. Before, they only warned.
- **A new module** applies `tavern.java-library` or `tavern.application`, and `tavern.game-data` if its tests read the dump.
- **Phase 5** follows: one home for the shared logic.
