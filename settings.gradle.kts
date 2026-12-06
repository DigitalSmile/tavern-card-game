// The convention plugins (ADR 0214): gwent.java, gwent.java-library, gwent.application, gwent.native,
// gwent.goldberry, gwent.game-data, gwent.shaders, gwent.calibration-bundle and gwent.repository-checks.
pluginManagement {
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
}

rootProject.name = "gwent"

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
