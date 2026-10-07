plugins {
    application
}

// Headless match runners: console driver (M1) and AI-vs-AI batches (M2).
dependencies {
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
