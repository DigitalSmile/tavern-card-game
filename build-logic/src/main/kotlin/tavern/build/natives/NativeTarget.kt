package tavern.build.natives

/**
 * The target of the native classifier jars Goldberry ships, one per platform (linux-x64, linux-aarch64,
 * macos-aarch64, windows-x64): libgoldberry (SDL, Blend2D) as `goldberry-natives` and
 * libgoldberry-media as `goldberry-media`'s `natives-<target>`.
 */
object NativeTarget {
    /** The target of the machine the build runs on. */
    val current: String
        get() = of(System.getProperty("os.name"), System.getProperty("os.arch"))

    /** The target of an operating system and architecture as the JVM names them. */
    fun of(osName: String, osArch: String): String {
        val os = osName.lowercase()
        val arch = if (osArch in setOf("aarch64", "arm64")) "aarch64" else "x64"
        return when {
            os.contains("mac") -> "macos-$arch"
            os.contains("win") -> "windows-$arch"
            else -> "linux-$arch"
        }
    }

    /** Launcher options for a desktop app using SDL on this native target. */
    fun desktopJvmArgs(target: String): List<String> =
        if (target.startsWith("macos-")) listOf("-XstartOnFirstThread") else emptyList()

    /** Media library classifier for this machine. */
    val media: String
        get() = "natives-$current"
}
