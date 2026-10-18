import gwent.build.natives.NativeTarget

plugins {
    id("gwent.application")
    id("gwent.native")
    id("gwent.goldberry")
    id("gwent.game-data")
}

// Offline tools: gwent.one asset grabber, card-import, the premium and atlas bakers,
// the cue map check and the palette sampler (plan section 4, :tools). Goldberry calls FFmpeg through FFM.
dependencies {
    implementation(project(":json"))
    implementation(project(":rules"))
    implementation(project(":cards"))
    implementation(project(":faces"))
    implementation(project(":audio"))
    implementation(project(":render"))
    implementation(libs.goldberry.media)
    runtimeOnly(variantOf(libs.goldberry.media) { classifier(NativeTarget.ffmpeg) })
    implementation(libs.slf4j.api)
    runtimeOnly(libs.logback.classic)
    testImplementation(libs.logback.classic)
    testImplementation(testFixtures(project(":render")))
    testImplementation(testFixtures(project(":cards")))
}

application {
    mainClass = "io.github.digitalsmile.gwent.tools.ToolsMain"
    applicationName = "gwent-tools"
}
