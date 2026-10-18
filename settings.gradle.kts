// The convention plugins (ADR 0214): gwent.java, gwent.java-library, gwent.application, gwent.native,
// gwent.goldberry, gwent.game-data, gwent.shaders, gwent.calibration-bundle and gwent.repository-checks.
pluginManagement {
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
        // Goldberry (UI and media) is consumed as -SNAPSHOT builds of master (docs/adr/0005), pinned in
        // gradle/libs.versions.toml.
        maven("https://central.sonatype.com/repository/maven-snapshots/") {
            name = "centralSnapshots"
            mavenContent { snapshotsOnly() }
            content { includeGroup("dev.goldberry") }
        }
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
