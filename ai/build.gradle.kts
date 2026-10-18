plugins {
    `java-library`
    `java-test-fixtures`
}

// Player controllers (plan section 7): the Agent API, tier 0 (random) and tier 1 (one-turn lookahead).
dependencies {
    api(project(":rules"))
    testImplementation(testFixtures(project(":rules")))
    // what the agents' tests share: a whole match between two agents
    testFixturesImplementation(testFixtures(project(":rules")))
    testFixturesImplementation(platform("org.junit:junit-bom:6.0.0"))
    testFixturesImplementation("org.junit.jupiter:junit-jupiter-api")
}
