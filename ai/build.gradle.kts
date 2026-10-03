plugins {
    `java-library`
}

// Player controllers (plan section 7): the Agent API, tier 0 (random) and tier 1 (one-turn lookahead).
dependencies {
    api(project(":rules"))
    testImplementation(testFixtures(project(":rules")))
}
