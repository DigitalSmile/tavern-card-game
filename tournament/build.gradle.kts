plugins {
    `java-library`
}

// The tournaments (M11, ADR 0166): game-flow 7.3's Series, Cups and Runs, headless. The Series controller
// (Bo1/3/5 Conquest, Lineups, Bans) plays its Matches on Match Hosts; the screens live in :app.
dependencies {
    api(project(":roster"))
    api(project(":host"))
    testImplementation(testFixtures(project(":rules")))
}
