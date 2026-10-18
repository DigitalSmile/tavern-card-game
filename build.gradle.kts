plugins {
    base
}

allprojects {
    group = "io.github.digitalsmile.gwent"
    version = "0.1.0-SNAPSHOT"

    repositories {
        mavenCentral()
        // Goldberry (UI and media) is consumed as -SNAPSHOT builds of master (docs/adr/0005).
        maven("https://central.sonatype.com/repository/maven-snapshots/") {
            name = "centralSnapshots"
            mavenContent { snapshotsOnly() }
            content { includeGroup("dev.goldberry") }
        }
    }

    // Every Goldberry module at the one pinned build, also where the BOM or another module asks
    // for the moving 2026.2-SNAPSHOT.
    val goldberryVersion: String by project
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "dev.goldberry") {
                useVersion(goldberryVersion)
                because("pinned Goldberry snapshot build (gradle.properties)")
            }
        }
    }
}

subprojects {
    apply(plugin = "java")

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }

    dependencies {
        "testImplementation"(platform("org.junit:junit-bom:6.0.0"))
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testImplementation"("org.junit.jupiter:junit-jupiter-params")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release = 25
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-serial", "-Werror"))
    }

    // The game reads the gwent.one dump at runtime (ADR 0017): tests, the console and batches get the
    // repository's data.json (git-ignored) unless GWENT_DATA points elsewhere.
    val gwentData = providers.environmentVariable("GWENT_DATA")
        .orElse(rootProject.layout.projectDirectory.file("data.json").asFile.path)
    // The grabbed pictures (the git-ignored ./dump): the game's card art and frame set (ADR 0049).
    val gwentAssets = providers.environmentVariable("GWENT_ASSETS")
        .orElse(rootProject.layout.projectDirectory.dir("dump").asFile.path)
    val gwentArt = providers.environmentVariable("GWENT_ART")
        .orElse(rootProject.layout.projectDirectory.dir("assets-local/game").asFile.path)
    // Without the dump (a machine that has none): the tests that read it are left out.
    val withoutData = providers.gradleProperty("gwent.withoutData").isPresent
    tasks.withType<JavaExec>().configureEach {
        systemProperty("gwent.data", gwentData.get())
        systemProperty("gwent.assets", gwentAssets.get())
        systemProperty("gwent.art", gwentArt.get())
    }

    tasks.withType<Test>().configureEach {
        systemProperty("gwent.data", gwentData.get())
        systemProperty("gwent.assets", gwentAssets.get())
        systemProperty("gwent.art", gwentArt.get())
        inputs.files(gwentData).withPropertyName("gwentData")
        // Only the game's tests read the pictures. They are the tests' inputs, so changed pictures rerun the
        // tests instead of serving a cached result (ADR 0207): the dump's folders the game reads, and the art.
        if (project.path == ":app") {
            inputs.files(fileTree(gwentAssets.get()) {
                include("art/max/**", "atlas/**", "ui/ss/font/**", "premium-baked/**")
            }).withPropertyName("gwentAssets").withPathSensitivity(PathSensitivity.RELATIVE)
            inputs.files(fileTree(gwentArt.get())).withPropertyName("gwentArt")
                .withPathSensitivity(PathSensitivity.RELATIVE)
        }
        // Tags (ADR 0208): `slow` runs in `slowTest` only, which `check` runs too; `gpuTest` runs the `gpu` ones
        // alone; `data` marks the tests that read data.json, left out with -Pgwent.withoutData.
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
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        }
    }
}

// The tagged runs beside `test` (ADR 0208), on the same compiled tests.
subprojects {
    plugins.withId("java") {
        val testSet = the<SourceSetContainer>()["test"]
        val slowTest = tasks.register<Test>("slowTest") {
            group = "verification"
            description = "Runs the tests tagged slow."
            testClassesDirs = testSet.output.classesDirs
            classpath = testSet.runtimeClasspath
            shouldRunAfter(tasks.named("test"))
        }
        tasks.register<Test>("gpuTest") {
            group = "verification"
            description = "Runs the tests tagged gpu."
            testClassesDirs = testSet.output.classesDirs
            classpath = testSet.runtimeClasspath
        }
        tasks.named("check") {
            dependsOn(slowTest)
        }
    }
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

// House rule: types are imported, never written fully qualified inline in code.
val checkImports = tasks.register("checkImports") {
    group = "verification"
    description = "Fails on fully qualified class names used inline instead of imports."
    val sources = fileTree(rootDir) {
        include("*/src/**/*.java")
        exclude("**/build/**")
    }
    val root = rootDir
    inputs.files(sources)
    doLast {
        val inline = Regex("""(?<![\w.])(java|javax|jdk|io\.github\.digitalsmile)\.([a-z_][a-z0-9_]*\.)*[A-Z]\w*""")
        val violations = sources.files.flatMap { file ->
            file.readLines().withIndex().filter { (_, line) ->
                val code = line.trim()
                !code.startsWith("import ") && !code.startsWith("package ") &&
                    !code.startsWith("//") && !code.startsWith("*") && !code.startsWith("/*") &&
                    inline.containsMatchIn(code.replace(Regex("\"([^\"\\\\]|\\\\.)*\""), "\"\""))
            }.map { (index, line) -> "${file.relativeTo(root)}:${index + 1}: ${line.trim()}" }
        }
        if (violations.isNotEmpty()) {
            throw GradleException("Inline fully qualified names, use imports:\n" + violations.joinToString("\n"))
        }
    }
}

// House rule (ADR 0208): a disabled test names the ADR it waits for, and STATUS.md's "Next" names that ADR.
val checkDisabled = tasks.register("checkDisabled") {
    group = "verification"
    description = "Fails on a @Disabled test whose ADR is not in STATUS.md's Next."
    val sources = fileTree(rootDir) {
        include("*/src/**/*.java")
        exclude("**/build/**")
    }
    val status = file("docs/STATUS.md")
    val root = rootDir
    inputs.files(sources)
    inputs.file(status)
    doLast {
        val next = status.readText().substringAfter("\n## Next")
        val adr = Regex("""ADR (\d{4})""")
        val violations = sources.files.flatMap { file ->
            val lines = file.readLines()
            lines.withIndex().filter { (_, line) -> line.trim().startsWith("@Disabled") }.mapNotNull { (index, line) ->
                // the reason may run over the next lines
                val reason = lines.subList(index, minOf(lines.size, index + 4)).joinToString(" ")
                val named = adr.findAll(reason).map { "ADR " + it.groupValues[1] }.toList()
                val tracked = named.any { next.contains(it) || next.contains(it.replace("ADR ", "adr/")) }
                if (tracked) null else "${file.relativeTo(root)}:${index + 1}: ${line.trim()}"
            }
        }
        if (violations.isNotEmpty()) {
            throw GradleException("Disabled tests must name an ADR that STATUS.md's Next names:\n" +
                violations.joinToString("\n"))
        }
    }
}

tasks.named("check") {
    dependsOn(checkImports, checkDisabled)
}
