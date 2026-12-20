import tavern.build.calibration.JvmFlags

plugins {
    id("tavern.application")
    id("tavern.game-data")
    id("tavern.calibration-bundle")
}

// Headless match runners: the console driver, AI-vs-AI batches and the calibration with its bundle.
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
    mainClass = "io.github.digitalsmile.tavern.sim.console.ConsoleMatch"
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}

// AI-vs-AI fuzzing batch: ./gradlew :sim:batch --args='10000 1'
tasks.register<JavaExec>("batch") {
    group = "verification"
    description = "Plays random-vs-random matches and checks invariants and replays."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass = "io.github.digitalsmile.tavern.sim.batch.BatchRunner"
    jvmArgs(JvmFlags.of(providers))
}

calibrationBundle {
    mainClass = "io.github.digitalsmile.tavern.sim.calibrate.CalibrationMain"
    roster = project(":roster").layout.projectDirectory.dir("src/main/resources/io/github/digitalsmile/tavern/roster")
    runners = rootProject.layout.projectDirectory.dir("scripts/calibration")
}
