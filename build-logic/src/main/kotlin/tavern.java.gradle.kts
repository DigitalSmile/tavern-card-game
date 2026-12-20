import tavern.build.checks.CheckImports
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

// Every module of the game (ADR 0214): Java 25 with all warnings as errors, JUnit with the tags of ADR 0208, and the
// house rule that types are imported.
plugins {
    java
}

val libs = the<VersionCatalogsExtension>().named("libs")

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    "testImplementation"(platform(libs.findLibrary("junit-bom").get()))
    "testImplementation"(libs.findLibrary("junit-jupiter").get())
    "testImplementation"(libs.findLibrary("junit-jupiter-params").get())
    "testRuntimeOnly"(libs.findLibrary("junit-platform-launcher").get())
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-serial", "-Werror"))
}

// Tags (ADR 0208): `slow` runs in `slowTest` only, which `check` runs too; `gpuTest` runs the `gpu` ones alone;
// `data` marks the tests that read data.json, left out with -Ptavern.withoutData.
val withoutData = providers.gradleProperty("tavern.withoutData").isPresent
tasks.withType<Test>().configureEach {
    useJUnitPlatform {
        when (name) {
            "test" -> excludeTags("slow")
            "slowTest" -> includeTags("slow")
            "gpuTest" -> includeTags("gpu")
        }
        if (withoutData) {
            excludeTags("data")
        }
    }
    testLogging {
        events("failed")
        exceptionFormat = TestExceptionFormat.FULL
    }
}

// The tagged runs beside `test`, on the same compiled tests.
val testSet = sourceSets["test"]
val slowTest = tasks.register<Test>("slowTest") {
    group = "verification"
    description = "Runs the tests tagged slow."
    testClassesDirs = testSet.output.classesDirs
    classpath = testSet.runtimeClasspath
    shouldRunAfter(tasks.test)
}
tasks.register<Test>("gpuTest") {
    group = "verification"
    description = "Runs the tests tagged gpu."
    testClassesDirs = testSet.output.classesDirs
    classpath = testSet.runtimeClasspath
}

val checkImports = tasks.register<CheckImports>("checkImports") {
    group = "verification"
    description = "Fails on fully qualified class names used inline instead of imports."
    sources.from(fileTree("src") { include("**/*.java") })
    base = rootProject.layout.projectDirectory
    marker = layout.buildDirectory.file("checks/imports.txt")
}

tasks.check {
    dependsOn(slowTest, checkImports)
}
