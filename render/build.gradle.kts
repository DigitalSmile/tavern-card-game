import tavern.build.natives.NativeTarget
import tavern.build.shaders.CompileShaders

plugins {
    id("tavern.java-library")
    id("tavern.native")
    id("tavern.goldberry")
    id("tavern.shaders")
    `java-test-fixtures`
}

// The board scene on SDL_GPU (plan section 4, :render): math, camera, the instanced card mesh,
// picking and the canvas3d renderer. It sees view data, never the rules (ADR 0038).
dependencies {
    api(platform(libs.goldberry.bom))
    api(libs.goldberry.gpu)
    // The video slots convert a decoded picture into a layer of their array (ADR 0108).
    api(libs.goldberry.media)
    // The colour tokens (ADR 0042) are JSON.
    implementation(project(":json"))
    // libgoldberry (SDL, Blend2D) for the GPU tests (ADR 0051).
    testRuntimeOnly(variantOf(libs.goldberry.natives) { classifier(NativeTarget.current) })
    // What the tests of render and the applications share (ADR 0204): @GpuTest with its offscreen GPU, the
    // pixel reader, and the applications' test logging (logback-test.xml and the check of their logback.xml).
    // Logback is the applications' backend: they bring it to their tests, the fixtures only compile against it.
    testFixturesImplementation(platform(libs.junit.bom))
    testFixturesImplementation(libs.junit.jupiter.api)
    testFixturesCompileOnly(libs.logback.classic)
}

// The GPU tests render through OffscreenGpu. Their golden pictures are rewritten with -Ptavern.golden.update
// (ADR 0051).
tasks.withType<Test>().configureEach {
    systemProperty("tavern.golden.dir", layout.projectDirectory.dir("src/test/resources/golden").asFile.path)
    if (providers.gradleProperty("tavern.golden.update").isPresent) {
        systemProperty("tavern.golden.update", "true")
    }
}

tasks.named<CompileShaders>("compileShaders") {
    output = layout.projectDirectory.dir("src/main/resources/io/github/digitalsmile/tavern/render/shaders")
}
