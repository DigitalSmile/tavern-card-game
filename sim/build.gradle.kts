import java.time.Instant

plugins {
    application
}

// Headless match runners: console driver (M1) and AI-vs-AI batches (M2).
dependencies {
    implementation(project(":json"))
    implementation(project(":rules"))
    implementation(project(":cards"))
    implementation(project(":ai"))
    implementation(project(":host"))
    implementation(project(":roster"))
    testImplementation(testFixtures(project(":rules")))
}

application {
    mainClass = "io.github.digitalsmile.gwent.sim.console.ConsoleMatch"
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}

// AI-vs-AI fuzzing batch: ./gradlew :sim:batch --args='10000 1'
tasks.register<JavaExec>("batch") {
    group = "verification"
    description = "Plays random-vs-random matches and checks invariants and replays."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass = "io.github.digitalsmile.gwent.sim.batch.BatchRunner"
    // Extra JVM flags, e.g. a JFR profile: -PbatchJvmArgs='-XX:StartFlightRecording=filename=/tmp/batch.jfr'
    jvmArgs(providers.gradleProperty("batchJvmArgs").map { it.split(' ').filter(String::isNotBlank) }.getOrElse(listOf()))
}

// The calibration of game-flow 2.5 (ADR 0107): ./gradlew :sim:calibrate --args='tune 12 1 8'
tasks.register<JavaExec>("calibrate") {
    group = "verification"
    description = "Plays the Characters' and the decks' round-robins and fits their Elo."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass = "io.github.digitalsmile.gwent.sim.calibrate.CalibrationMain"
    workingDir = rootDir
    jvmArgs(providers.gradleProperty("batchJvmArgs").map { it.split(' ').filter(String::isNotBlank) }.getOrElse(listOf()))
}

// The calibration bundle (ADR 0107): the game's jars, an editable copy of the roster, the dump and the
// runners of scripts/calibration, to run the calibration on another machine without build tools.
// -Pgwent.windowsJdk=<an unpacked Windows JDK of this build's Java version> adds a Windows runtime linked
// from its jmods: ./gradlew :sim:calibrationZip -Pgwent.windowsJdk=$HOME/.jdks/windows/jdk25.0.4_8

// The JDK modules the jars need, as jdeps sees them; jlink reads the list as an argument file.
val calibrationModules = tasks.register<Exec>("calibrationModules") {
    val jdk = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(25) }
        .map { it.metadata.installationPath.asFile.path }
    val jars = files(tasks.named("jar"), configurations.named("runtimeClasspath"))
    val list = layout.buildDirectory.file("calibration/modules.txt").get().asFile
    inputs.files(jars)
    outputs.file(list)
    executable = "${jdk.get()}/bin/jdeps"
    argumentProviders.add(CommandLineArgumentProvider {
        listOf("--print-module-deps", "--ignore-missing-deps", "--multi-release", "25", "--class-path",
            jars.files.joinToString(File.pathSeparator) { it.path }) + jars.files.map { it.path }
    })
    doFirst {
        list.parentFile.mkdirs()
        standardOutput = list.outputStream()
    }
}

val calibrationRuntime = tasks.register<Exec>("calibrationRuntime") {
    group = "distribution"
    description = "Links a Windows Java runtime for the calibration bundle from -Pgwent.windowsJdk's jmods."
    val target = providers.gradleProperty("gwent.windowsJdk")
    // jlink from the target's vendor, Corretto: GraalVM's jlink links in jdk.internal.vm.ci and switches on
    // the JVMCI compiler, which a runtime without the Graal compiler cannot start ("Cannot use JVMCI compiler").
    val jdk = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(25)
        vendor = JvmVendorSpec.AMAZON
    }.map { it.metadata.installationPath.asFile.path }
    val modules = layout.buildDirectory.file("calibration/modules.txt").get().asFile
    val runtime = layout.buildDirectory.dir("calibration/runtime").get().asFile
    onlyIf("gwent.windowsJdk is set") { target.isPresent }
    dependsOn(calibrationModules)
    inputs.file(modules)
    inputs.property("windowsJdk", target.orElse(""))
    outputs.dir(runtime)
    executable = "${jdk.get()}/bin/jlink"
    args("--module-path", "${target.getOrElse("")}/jmods", "--add-modules", "@${modules.path}", "--output", runtime.path,
        "--strip-debug", "--no-header-files", "--no-man-pages", "--compress", "zip-6")
    doFirst {
        runtime.deleteRecursively()
    }
    // A runtime with modules or JVM options nobody asked for may not start (GraalVM's jlink above).
    val jimage = jdk.map { "$it/bin/jimage" }
    doLast {
        val wanted = modules.readText().trim().split(',').map { it.trim() }.toSortedSet()
        val linked = runtime.resolve("release").readLines().first { it.startsWith("MODULES=") }
            .substringAfter('=').trim('"').split(' ').filter { it.isNotBlank() }.toSortedSet()
        check(linked == wanted) { "the runtime has the modules $linked, not $wanted: link it again" }
        val listing = ProcessBuilder(jimage.get(), "list", runtime.resolve("lib/modules").path)
            .redirectErrorStream(true).start().inputStream.bufferedReader().readText()
        check(listing.lines().none { it.trim() == "jdk/internal/vm/options" }) {
            "the runtime has JVM options linked in (jdk/internal/vm/options): link it again"
        }
    }
}

// What the bundle was made from, for its runners' logs: the commit (and whether the tree had changes) and
// the time.
val calibrationVersion = tasks.register("calibrationVersion") {
    val commit = providers.exec { commandLine("git", "rev-parse", "--short", "HEAD") }.standardOutput.asText
    val changes = providers.exec { commandLine("git", "status", "--porcelain") }.standardOutput.asText
    val file = layout.buildDirectory.file("calibration/version.txt").get().asFile
    outputs.file(file)
    outputs.upToDateWhen { false }
    doLast {
        val dirty = if (changes.get().isBlank()) "" else " with uncommitted changes"
        file.writeText("commit ${commit.get().trim()}$dirty\nmade ${Instant.now()}\n")
    }
}

val calibrationBundle = tasks.register<Sync>("calibrationBundle") {
    group = "distribution"
    description = "Assembles the calibration bundle in build/calibration/gwent-calibration."
    into(layout.buildDirectory.dir("calibration/gwent-calibration"))
    into("lib") {
        from(tasks.named("jar"))
        from(configurations.named("runtimeClasspath"))
    }
    into("roster") {
        from(project(":roster").layout.projectDirectory.dir("src/main/resources/io/github/digitalsmile/gwent/roster"))
    }
    into("runtime") {
        from(calibrationRuntime)
    }
    from(rootProject.layout.projectDirectory.dir("scripts/calibration"))
    from(calibrationVersion)
    // jlink leaves its legal files read-only, which a new bundle could not overwrite
    filePermissions { unix("rw-r--r--") }
    filesMatching("**/*.sh") {
        permissions { unix("rwxr-xr-x") }
    }
    from(providers.environmentVariable("GWENT_DATA").orElse(rootProject.layout.projectDirectory.file("data.json").asFile.path))
    // a run's outputs survive a new bundle
    preserve {
        include("run/**")
    }
}

tasks.register<Zip>("calibrationZip") {
    group = "distribution"
    description = "Zips the calibration bundle into build/distributions/gwent-calibration.zip."
    archiveFileName = "gwent-calibration.zip"
    from(calibrationBundle) {
        into("gwent-calibration")
        exclude("run/**")
    }
    // the bundle's own permissions: its runner stays executable
    useFileSystemPermissions()
}
