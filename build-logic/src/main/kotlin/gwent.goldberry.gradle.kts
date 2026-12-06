import org.gradle.api.artifacts.VersionCatalogsExtension

// Goldberry's BOM aligns toolkit modules and native classifiers at the version in the catalog.
plugins {
    java
}

val libs = the<VersionCatalogsExtension>().named("libs")

dependencies {
    "implementation"(platform(libs.findLibrary("goldberry-bom").get()))
}
