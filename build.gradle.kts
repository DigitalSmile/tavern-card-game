// The modules' build logic lives in the convention plugins of build-logic (ADR 0214); the root holds the
// repository's checks and the root `run`.
plugins {
    id("tavern.repository-checks")
}

allprojects {
    group = "io.github.digitalsmile.tavern"
    version = "0.1.0-SNAPSHOT"
}

// `./gradlew run` at the root starts the game (:app). Gradle would otherwise run every project's `run`,
// and :sim's console match then waits on stdin for ever after the game's window is closed. The other
// applications run only when named by path: ./gradlew :sim:run, ./gradlew :tools:run (ADR 0039).
val requestedTasks = gradle.startParameter.taskNames.map { it.removePrefix(":") }
subprojects {
    if (path != ":app") {
        val runPath = "${path.removePrefix(":")}:run"
        val namedByPath = runPath in requestedTasks
        plugins.withId("application") {
            tasks.named("run") {
                onlyIf("an application other than the game runs only as ./gradlew :$runPath") { namedByPath }
            }
        }
    }
}

// The convention plugins' own tests run with the build's.
tasks.check {
    dependsOn(gradle.includedBuild("build-logic").task(":check"))
}
