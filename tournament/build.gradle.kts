plugins {
    id("tavern.java-library")
    id("tavern.game-data")
}

// The tournaments (ADR 0166, ADR 0167): game-flow 7.3's Series, Cups and Runs, headless. The Series
// controller (Bo1/3/5 Conquest, Lineups, Bans) plays its Matches on Match Hosts, the Tournament Controller a
// Cup's other Series in the background; Score comes from :profile. The screens live in :app.
dependencies {
    api(project(":roster"))
    api(project(":profile"))
    api(project(":host"))
    testImplementation(testFixtures(project(":host")))
}
