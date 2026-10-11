plugins {
    `java-library`
    `java-test-fixtures`
}

// Multiplayer's transport (M13, ADR 0197): the records of the Intent / View boundary as JSON in
// length-prefixed frames over TCP, optionally TLS; a Match Host served to Remote Seats and the client
// that plays a Seat from another process; the lobby before the matches. No dependency beyond the game's
// own modules and the JDK.
dependencies {
    api(project(":host"))
    // the lobby's Series, Lineups and Predefined decks (ADR 0199)
    api(project(":tournament"))
    implementation(project(":json"))
    testImplementation(testFixtures(project(":rules")))
    testImplementation(project(":cards"))
    // the cards, the clients and the players the tests and gwent-host's tests share
    testFixturesApi(project(":cards"))
    testFixturesImplementation(project(":json"))
}
