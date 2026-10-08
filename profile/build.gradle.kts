plugins {
    `java-library`
}

// The player's profile (M7, ADR 0075): the collection, the decks built from it, the deck builder's
// rules and filters, and the profile file; since M9 (ADR 0100) it grows into game-flow's Record:
// Score, the ladders, the Rating, the Dossiers and the settings. Headless: the screens live in :app.
dependencies {
    api(project(":cards"))
    api(project(":roster"))
    testImplementation(testFixtures(project(":rules")))
}
