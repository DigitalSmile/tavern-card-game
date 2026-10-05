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

// The Goldberry shell (plan section 4, :app). For now the Spike A board: the :render scene in a
// canvas3d, a widget overlay over it and the pointer falling through to the scene (ADR 0038).
dependencies {
    implementation(project(":render"))
    implementation(project(":rules"))
    implementation(project(":cards"))
    runtimeOnly(platform("dev.goldberry:goldberry-bom:$goldberryVersion"))
    runtimeOnly("dev.goldberry:goldberry-natives::$nativesTarget")
    implementation("org.slf4j:slf4j-api:$slf4jVersion")
    runtimeOnly("ch.qos.logback:logback-classic:$logbackVersion")
    testImplementation("ch.qos.logback:logback-classic:$logbackVersion")
    testImplementation(testFixtures(project(":rules")))
}

application {
    mainClass = "io.github.digitalsmile.gwent.app.spike.SpikeA"
    // Goldberry calls SDL and libgoldberry through FFM.
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

tasks.test {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}
