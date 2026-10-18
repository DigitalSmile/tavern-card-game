plugins {
    id("gwent.java-library")
    `java-test-fixtures`
}

// Player controllers (plan section 7): the Agent API, tier 0 (random) and tier 1 (one-turn lookahead).
dependencies {
    api(project(":rules"))
    testImplementation(testFixtures(project(":rules")))
    // what the agents' tests share: a whole match between two agents
    testFixturesImplementation(testFixtures(project(":rules")))
    testFixturesImplementation(platform(libs.junit.bom))
    testFixturesImplementation(libs.junit.jupiter.api)
}
