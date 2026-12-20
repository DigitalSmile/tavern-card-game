plugins {
    id("tavern.java-library")
    id("tavern.game-data")
}

// The player's profile (ADR 0075): the collection, the decks built from it, the deck builder's
// rules and filters, and the profile file with game-flow's Record (ADR 0100): Score, the ladders,
// the Rating, the Dossiers and the settings. Headless: the screens live in :app.
dependencies {
    api(project(":cards"))
    api(project(":roster"))
    testImplementation(testFixtures(project(":rules")))
}
