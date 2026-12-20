import tavern.build.natives.NativeTarget

plugins {
    id("tavern.application")
    id("tavern.native")
    id("tavern.goldberry")
    id("tavern.game-data")
}

// Offline tools: the card database asset grabber, card-import, the premium and atlas bakers,
// the cue map check and the palette sampler (plan section 4, :tools). Goldberry's media library uses FFM.
dependencies {
    implementation(project(":json"))
    implementation(project(":rules"))
    implementation(project(":cards"))
    implementation(project(":faces"))
    implementation(project(":audio"))
    implementation(project(":render"))
    implementation(libs.goldberry.media)
    runtimeOnly(variantOf(libs.goldberry.media) { classifier(NativeTarget.media) })
    implementation(libs.slf4j.api)
    runtimeOnly(libs.logback.classic)
    testImplementation(libs.logback.classic)
    testImplementation(testFixtures(project(":render")))
    testImplementation(testFixtures(project(":cards")))
}

application {
    mainClass = "io.github.digitalsmile.tavern.tools.ToolsMain"
    applicationName = "tavern-tools"
}
