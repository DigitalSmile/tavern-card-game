plugins {
    id("tavern.java-library")
    id("tavern.game-data")
    `java-test-fixtures`
}

// The Match Host (ADR 0093): one match behind the Intent / View boundary of game-flow section 8.
// Seats ask with Intents, the host applies them and answers every Seat and spectators with a View
// that holds nothing they may not know. Headless: the game, the sim, the tournaments and :net use it.
dependencies {
    api(project(":rules"))
    api(project(":ai"))
    testImplementation(testFixtures(project(":rules")))
    testImplementation(project(":cards"))
    // what the tests of the hosts above share: waiting on another thread (ADR 0209), and the players who
    // wait for a test's answer or pass every round
    testFixturesImplementation(platform(libs.junit.bom))
    testFixturesImplementation(libs.junit.jupiter.api)
}
