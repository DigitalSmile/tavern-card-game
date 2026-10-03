plugins {
    `java-library`
}

// Card catalog loaded from card-import output, plus ability scripts (plan section 5).
dependencies {
    implementation(project(":json"))
    api(project(":rules"))
    testImplementation(testFixtures(project(":rules")))
}
