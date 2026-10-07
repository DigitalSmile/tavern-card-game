plugins {
    `java-library`
}

// The roster (M9, ADR 0098): game-flow's deck pool and, from slice 2, its Characters, as data in this
// module's resources. Headless: the screens live in :app, the matches on :host.
dependencies {
    api(project(":cards"))
    testImplementation(testFixtures(project(":rules")))
    testImplementation(project(":host"))
}
