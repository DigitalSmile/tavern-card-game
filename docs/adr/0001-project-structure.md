# ADR 0001 — Project structure, build and code conventions

Status: Accepted (M0, 2026-10-03). Amended since: third-party dependencies come in where an ADR takes them up: Goldberry ([ADR 0005](0005-goldberry-dependency-and-media-probe.md)), then SLF4J and Logback ([ADR 0039](0039-logback-and-the-root-run-task.md)); the planned `:meta` module was never created, its work went to `:profile`, `:roster` and `:tournament`; the build has 16 modules (README's module table); test tags, shared fixtures and the `checkDisabled` rule since [ADR 0208](0208-refactoring-phase-1a-retired-tests-and-tags.md).

## Context

The plan (`docs/design/tavern-card-game-plan.md`, sections 2 and 4) asks for Java 25+, a Gradle multi-module build in the Kotlin DSL, no third-party Java dependencies, and a module split along `:rules`, `:cards`, `:ai`, `:meta`, `:sim`, `:render`, `:audio`, `:app`, `:tools`. Only some modules have work in M0/M1, and the asset dump (CD PROJEKT RED IP) must never enter the repository.

## Decision

1. **Modules are created when they get code.** Today: `:json`, `:rules`, `:cards`, `:ai` (since [ADR 0009](0009-ai-tier-1.md)), `:sim`, `:tools`. `:meta`, `:render`, `:audio` and `:app` follow at their milestones. `:json` is an addition to the plan: the tools and the runtime card pool both read JSON and the no-dependency rule leaves no library to use.
2. **Dependency direction:** `:json` and `:rules` depend on nothing; `:cards` → `:rules`, `:json`; `:tools` → `:rules`, `:json`, `goldberry-media` (since [ADR 0005](0005-goldberry-dependency-and-media-probe.md)) (card-import maps straight onto the rules enums, so the generated data cannot drift from the rules vocabulary); `:ai` → `:rules`; `:sim` → `:rules`, `:cards`, `:ai`.
3. **Build:** root `build.gradle.kts` configures every subproject: Java toolchain 25, `--release 25`, `-Xlint:all -Werror`, JUnit Jupiter 6. Configuration cache and build cache are on. Run Gradle with `JAVA_HOME` pointing at a JDK 25 (e.g. `~/.jdks/corretto-25.0.4.1`).
4. **Language level:** current JDK 25 features where they fit: records, sealed hierarchies, pattern matching for `switch` with record patterns and guards, unnamed variables `_`, Markdown doc comments `///`, instance `main` methods, `IO`, sequenced collections, virtual threads. **No preview features** (primitive patterns, structured concurrency): they would force `--enable-preview` on every module, test task and the packaged runtime.
5. **Packages:** every module splits into feature packages below `io.github.digitalsmile.tavern.<module>` (e.g. `tools.grabber.http`, `rules.engine`); nothing lives in a module's root package except its entry point.
6. **Imports, never inline qualified names.** Enforced by the `checkImports` task, which `check` depends on: it fails on any `java.…`, `javax.…`, `jdk.…` or `io.github.digitalsmile.…` type written fully qualified outside import/package lines and comments.
7. **Assets outside the repo.** Grabbed files and card-import output go to a configurable directory (default `./dump`, git-ignored). Test fixtures are synthetic; no CD PROJEKT RED text, art or audio is committed.

## Consequences

- Adding a module means one `include(...)` line and a short `build.gradle.kts`; conventions come from the root.
- `-Werror` keeps every module warning-free; new lints in future JDKs may need small fixes.
- JPMS `module-info` is not used yet; it can be added once packaging with jlink (plan section 2) starts.
