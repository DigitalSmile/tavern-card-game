import org.gradle.api.artifacts.VersionCatalogsExtension

// A module on Goldberry, the UI and media toolkit (ADR 0005), at the one pinned snapshot build of the catalog
// (ADR 0026): its BOM, and every dev.goldberry module forced to that build, also where the BOM or another module's
// metadata asks for the moving 2026.2-SNAPSHOT.
plugins {
    java
}

val libs = the<VersionCatalogsExtension>().named("libs")
val pinned = libs.findVersion("goldberry").get().requiredVersion

dependencies {
    "implementation"(platform(libs.findLibrary("goldberry-bom").get()))
}

configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "dev.goldberry") {
            useVersion(pinned)
            because("pinned Goldberry snapshot build (gradle/libs.versions.toml)")
        }
    }
}
