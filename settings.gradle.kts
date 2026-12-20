// The convention plugins (ADR 0214): tavern.java, tavern.java-library, tavern.application, tavern.native,
// tavern.goldberry, tavern.game-data, tavern.shaders, tavern.calibration-bundle and tavern.repository-checks.
pluginManagement {
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
}

rootProject.name = "tavern-card-game"

include(
    "json",
    "rules",
    "cards",
    "profile",
    "roster",
    "faces",
    "ai",
    "host",
    "net",
    "dedicated",
    "tournament",
    "sim",
    "tools",
    "render",
    "audio",
    "app",
)
