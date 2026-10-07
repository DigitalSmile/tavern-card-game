plugins {
    `java-library`
}

// The player's profile (M7, ADR 0075): the collection, the decks built from it, the deck builder's
// rules and filters, and the profile file. Headless: the screens live in :app.
dependencies {
    api(project(":cards"))
    testImplementation(testFixtures(project(":rules")))
}
