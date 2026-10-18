plugins {
    application
}

val goldberryVersion: String by project
val slf4jVersion: String by project
val logbackVersion: String by project

// libgoldberry (SDL, Blend2D) ships as goldberry-natives classifier jars, one per target
// (linux-x64, linux-aarch64, macos-aarch64, windows-x64).
val nativesTarget: String = run {
    val os = System.getProperty("os.name").lowercase()
    val arch = if (System.getProperty("os.arch") in setOf("aarch64", "arm64")) "aarch64" else "x64"
    when {
        os.contains("mac") -> "macos-$arch"
        os.contains("win") -> "windows-$arch"
        else -> "linux-$arch"
    }
}

// The Goldberry shell (plan section 4, :app): the game, its menus and its matches on the :render
// board (ADR 0043); --spike runs the demo board of SpikeA (ADR 0038).
dependencies {
    implementation(project(":json"))
    implementation(project(":render"))
    implementation(project(":rules"))
    implementation(project(":cards"))
    implementation(project(":profile"))
    implementation(project(":faces"))
    implementation(project(":ai"))
    implementation(project(":host"))
    implementation(project(":roster"))
    implementation(project(":tournament"))
    implementation(platform("dev.goldberry:goldberry-bom:$goldberryVersion"))
    // Premium cards' videos (ADR 0072): the player, and FFmpeg for this target.
    implementation("dev.goldberry:goldberry-media")
    runtimeOnly("dev.goldberry:goldberry-media::ffmpeg-$nativesTarget")
    runtimeOnly("dev.goldberry:goldberry-natives::$nativesTarget")
    implementation("org.slf4j:slf4j-api:$slf4jVersion")
    runtimeOnly("ch.qos.logback:logback-classic:$logbackVersion")
    // The libraries log through System.Logger (the Tournament Controller's broken Series, ADR 0207).
    runtimeOnly("org.slf4j:slf4j-jdk-platform-logging:$slf4jVersion")
    testImplementation("ch.qos.logback:logback-classic:$logbackVersion")
    testImplementation(testFixtures(project(":render")))
    testImplementation(testFixtures(project(":rules")))
    testImplementation(testFixtures(project(":host")))
}

application {
    mainClass = "io.github.digitalsmile.gwent.app.GwentApp"
    // Goldberry calls SDL and libgoldberry through FFM.
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

tasks.test {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

// The game's faces (ADR 0132): Spectral and Spectral SC from the owner's assets-local/fonts, with their
// licence, among :app's resources beside GameFace, which names them to the font book.
tasks.processResources {
    from(rootProject.file("assets-local/fonts/spectral")) {
        include("*.ttf", "OFL.txt")
        into("io/github/digitalsmile/gwent/app/theme/font")
    }
}
