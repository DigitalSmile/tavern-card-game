plugins {
    `java-library`
}

// The Match Host (M8, ADR 0093): one match behind the Intent / View boundary of game-flow section 8.
// Seats ask with Intents, the host applies them and answers every Seat and spectators with a View
// that holds nothing they may not know. Headless: the game, the sim and later gwent-host use it.
dependencies {
    api(project(":rules"))
    api(project(":ai"))
    testImplementation(testFixtures(project(":rules")))
    testImplementation(project(":cards"))
}
