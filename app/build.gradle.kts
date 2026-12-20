import tavern.build.natives.NativeTarget

plugins {
    id("tavern.application")
    id("tavern.native")
    id("tavern.goldberry")
    id("tavern.game-data")
}

// The Goldberry shell (plan section 4, :app): the game, its menus and its matches on the :render
// board (ADR 0043). Goldberry calls SDL and libgoldberry through FFM.
dependencies {
    implementation(project(":json"))
    implementation(project(":render"))
    implementation(project(":rules"))
    implementation(project(":cards"))
    implementation(project(":profile"))
    implementation(project(":faces"))
    implementation(project(":ai"))
    implementation(project(":host"))
    implementation(project(":roster"))
    implementation(project(":tournament"))
    // Premium cards' videos (ADR 0072): the player and its native library for this target.
    implementation(libs.goldberry.media)
    runtimeOnly(variantOf(libs.goldberry.media) { classifier(NativeTarget.media) })
    runtimeOnly(variantOf(libs.goldberry.natives) { classifier(NativeTarget.current) })
    implementation(libs.slf4j.api)
    runtimeOnly(libs.logback.classic)
    // The libraries log through System.Logger (the Tournament Controller's broken Series, ADR 0207).
    runtimeOnly(libs.slf4j.jdk.platform.logging)
    testImplementation(libs.logback.classic)
    testImplementation(testFixtures(project(":render")))
    testImplementation(testFixtures(project(":rules")))
    testImplementation(testFixtures(project(":host")))
}

application {
    applicationName = rootProject.name
    mainClass = "io.github.digitalsmile.tavern.app.TavernApp"
    // SDL's Cocoa video driver needs the game JVM's main method on the process's first thread.
    applicationDefaultJvmArgs = applicationDefaultJvmArgs + NativeTarget.desktopJvmArgs(NativeTarget.current)
}

// Only the game's tests read the pictures (ADR 0207).
gameData {
    testsReadPictures()
}

tasks.test {
    // The portrait repaint regression measures live native allocations in the test JVM.
    jvmArgs("-XX:NativeMemoryTracking=summary")
}
