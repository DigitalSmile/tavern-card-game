# ADR 0039 — Logging through Logback, and `./gradlew run` starts the game

Status: Accepted (2026-10-05, owner's request after Spike A). Amended by [ADR 0214](0214-refactoring-phase-4-build-logic.md): the versions are in `gradle/libs.versions.toml`.

## Context

1. **No log.** Goldberry logs through the SLF4J API (`slf4j-api` 2.0.19 arrives with it). Tavern Card Game shipped no SLF4J backend, so SLF4J fell back to its no-op logger and printed its "No SLF4J providers were found" warning. Goldberry's log was dropped: the window opening, the video driver, the GPU device, the presentation mode, the frame summary at exit and any warning or error. The owner asked for Logback.
2. **"The app is not closing properly".** The IntelliJ run configuration "tavern [run]" runs the Gradle task `run` at the root project. An unqualified task name selects that task in every project, so it started `:app:run` (Spike A), `:tools:run` and `:sim:run`. `:sim:run` is the interactive console match, which reads stdin. After the game's window was closed, the build kept waiting on the console, so the run never ended. The window itself closes cleanly: a real `WM_DELETE_WINDOW` sent to the X11 window (Goldberry prefers X11 on GNOME Wayland) closes it within about 40 ms and the JVM exits about 0.2 s later.

## Decision

1. **Logback is the SLF4J backend of the applications.** `:app` and `:tools` take `ch.qos.logback:logback-classic` 1.6.5 at runtime. It is built against SLF4J 2.0.19, the version Goldberry uses. Both versions are in `gradle.properties` (`slf4jVersion`, `logbackVersion`). The libraries (`:rules`, `:cards`, `:ai`, `:render`) bind no backend; whoever runs them chooses. This is the second non-JDK dependency after Goldberry, and it is runtime only. Game code logs through the SLF4J API: `implementation("org.slf4j:slf4j-api")` in `:app` and `:tools`.
2. **One configuration per application, to stderr.** Both `app/src/main/resources/logback.xml` and `tools/src/main/resources/logback.xml` use the pattern `HH:mm:ss.SSS LEVEL [thread] logger - message`. Logs go to stderr, so stdout stays the program's own output: the tools' reports, a piped `card-import`. `io.github.digitalsmile.tavern` and `dev.goldberry` log at INFO, and everything else at WARN. `-Dtavern.log.level=DEBUG` (or `TRACE`) raises both. Logback's own start-up chatter is off (`NopStatusListener`). Tests use `logback-test.xml` at WARN.
3. **Spike A logs its report** through SLF4J instead of `System.out`: the presentation, the renderer's CPU time and the captured PNG.
4. **`./gradlew run` at the root starts the game, and only the game.** The root build gives every other application's `run` an `onlyIf`: it runs only when named by its path (`./gradlew :sim:run`, `./gradlew :tools:run`, as the README already writes them). The root `run` and the IDE's "tavern [run]" now start `:app:run` alone, and they end when its window closes.

## Rejected

- **`java.util.logging` or `System.Logger` without a backend.** Goldberry speaks SLF4J. Bridging it to JUL would still need a binding jar and gives a poorer configuration.
- **`slf4j-simple`.** It was the minimum, but the owner asked for Logback, which gives per-logger levels and patterns from one file.
- **Disabling `:sim:run` and `:tools:run`, or renaming them.** The README's commands use both.
- **Fixing only the IDE configuration.** `./gradlew run` in a terminal had the same trap.

## Consequences

- Goldberry's log is visible. A run shows the video driver, the GPU device's creation time, the presentation, and the frame and present summaries at exit, for example `[GPU] device ready in 333 ms: vulkan`.
- `README.md` no longer says Goldberry is the only non-JDK dependency.
- Tests: `LoggingConfigurationTest` in `:app` and `:tools`. SLF4J is bound to Logback, and the shipped `logback.xml` loads without warnings and sets the levels above. The root `run` was checked by hand: `./gradlew run --args='--frames=30'` runs `:app:run` and skips `:sim:run` and `:tools:run` by their `onlyIf`; `./gradlew :sim:run` still starts the console.
