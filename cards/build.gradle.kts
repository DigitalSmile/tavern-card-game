plugins {
    id("tavern.java-library")
    id("tavern.game-data")
    `java-test-fixtures`
}

// Card pool read from the card database dump (data.json) at runtime, plus ability scripts (plan section 5, ADR 0017).
// The test fixtures carry a synthetic six-card dump that :tools tests share.
dependencies {
    api(project(":json"))
    api(project(":rules"))
    testImplementation(testFixtures(project(":rules")))
}
