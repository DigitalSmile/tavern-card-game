plugins {
    `java-library`
}

// The roster (M9, ADR 0098, ADR 0099): game-flow's deck pool and its Characters, as data in this
// module's resources, and the Characters' Personas on :ai. Headless: the screens live in :app, the
// matches on :host.
dependencies {
    api(project(":cards"))
    api(project(":ai"))
    testImplementation(testFixtures(project(":rules")))
    testImplementation(testFixtures(project(":host")))
    testImplementation(project(":host"))
}
