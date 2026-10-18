plugins {
    application
}

val goldberryVersion: String by project
val slf4jVersion: String by project
val logbackVersion: String by project

// FFmpeg ships as goldberry-media classifier jars, one per target (linux-x64, linux-aarch64, macos-aarch64, windows-x64).
val ffmpegTarget: String = run {
    val os = System.getProperty("os.name").lowercase()
    val arch = if (System.getProperty("os.arch") in setOf("aarch64", "arm64")) "aarch64" else "x64"
    when {
        os.contains("mac") -> "macos-$arch"
        os.contains("win") -> "windows-$arch"
        else -> "linux-$arch"
    }
}

// Offline tools: gwent.one asset grabber, card-import, the media probe, the premium and atlas bakers,
// the cue map check and the palette sampler (plan section 4, :tools).
dependencies {
    implementation(project(":json"))
    implementation(project(":rules"))
    implementation(project(":cards"))
    implementation(project(":faces"))
    implementation(project(":audio"))
    implementation(project(":render"))
    implementation(platform("dev.goldberry:goldberry-bom:$goldberryVersion"))
    implementation("dev.goldberry:goldberry-media")
    runtimeOnly("dev.goldberry:goldberry-media::ffmpeg-$ffmpegTarget")
    implementation("org.slf4j:slf4j-api:$slf4jVersion")
    runtimeOnly("ch.qos.logback:logback-classic:$logbackVersion")
    testImplementation("ch.qos.logback:logback-classic:$logbackVersion")
    testImplementation(testFixtures(project(":render")))
    testImplementation(testFixtures(project(":cards")))
}

application {
    mainClass = "io.github.digitalsmile.gwent.tools.ToolsMain"
    applicationName = "gwent-tools"
    // Goldberry calls FFmpeg through FFM.
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

tasks.test {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}
