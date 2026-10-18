import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import javax.inject.Inject

plugins {
    `java-library`
    `java-test-fixtures`
}

val goldberryVersion: String by project
val logbackVersion: String by project

// libgoldberry (SDL, Blend2D) for the GPU tests (ADR 0051), one classifier jar per target.
val nativesTarget: String = run {
    val os = System.getProperty("os.name").lowercase()
    val arch = if (System.getProperty("os.arch") in setOf("aarch64", "arm64")) "aarch64" else "x64"
    when {
        os.contains("mac") -> "macos-$arch"
        os.contains("win") -> "windows-$arch"
        else -> "linux-$arch"
    }
}

// The board scene on SDL_GPU (plan section 4, :render): math, camera, the instanced card mesh,
// picking and the canvas3d renderer. It sees view data, never the rules (ADR 0038).
dependencies {
    api(platform("dev.goldberry:goldberry-bom:$goldberryVersion"))
    api("dev.goldberry:goldberry-gpu")
    // The video slots convert a decoded picture into a layer of their array (ADR 0108).
    api("dev.goldberry:goldberry-media")
    // The colour tokens (ADR 0042) are JSON.
    implementation(project(":json"))
    testRuntimeOnly("dev.goldberry:goldberry-natives::$nativesTarget")
    // What the tests of render and the applications share (ADR 0204): @GpuTest with its offscreen GPU, the
    // pixel reader, and the applications' test logging (logback-test.xml and the check of their logback.xml).
    // Logback is the applications' backend: they bring it to their tests, the fixtures only compile against it.
    testFixturesImplementation(platform("org.junit:junit-bom:6.0.0"))
    testFixturesImplementation("org.junit.jupiter:junit-jupiter-api")
    testFixturesCompileOnly("ch.qos.logback:logback-classic:$logbackVersion")
}

// The GPU tests render through OffscreenGpu: SDL and libgoldberry through FFM. Their golden pictures
// are rewritten with -Pgwent.golden.update (ADR 0051).
tasks.test {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    systemProperty("gwent.golden.dir", layout.projectDirectory.dir("src/test/resources/golden").asFile.path)
    if (providers.gradleProperty("gwent.golden.update").isPresent) {
        systemProperty("gwent.golden.update", "true")
    }
}

// ============================================================================
// Shaders (ADR 0038, as Goldberry's ADR-0476)
//
// HLSL in src/main/shaders, compiled on purpose, not as part of `build`, into the three formats
// SDL_GPU takes: SPIR-V (Vulkan) and DXIL (Direct3D 12) by DXC, and MSL (Metal) by SPIRV-Cross from
// the SPIR-V. The output is committed under src/main/resources with shaders.properties recording
// each source's SHA-256, taken over the source followed by the files it includes (`.hlsli`, ADR 0052);
// ShaderManifestTest fails when a source and its bytecode disagree, so a machine without the tools
// still builds and tests.
//
//   ./gradlew :render:compileShaders -Pgwent.dxc=<dxc> -Pgwent.spirvCross=<spirv-cross>
//
// Without the properties the task takes $DXC and $SPIRV_CROSS, then `dxc` and `spirv-cross` on the
// PATH. DXC ships with the Vulkan SDK and as release archives of microsoft/DirectXShaderCompiler;
// SPIRV-Cross with the Vulkan SDK or built from KhronosGroup/SPIRV-Cross.
// ============================================================================
abstract class CompileShaders @Inject constructor(private val exec: ExecOperations) : DefaultTask() {

    @get:InputDirectory
    abstract val sources: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @get:Input
    abstract val dxc: Property<String>

    @get:Input
    abstract val spirvCross: Property<String>

    @TaskAction
    fun compile() {
        for ((tool, value) in listOf("dxc (-Pgwent.dxc, \$DXC)" to dxc.get(),
                "spirv-cross (-Pgwent.spirvCross, \$SPIRV_CROSS)" to spirvCross.get())) {
            if (value.isEmpty()) {
                throw GradleException("compileShaders needs $tool; neither is set and it is not on the PATH")
            }
        }
        val out = output.get().asFile
        out.listFiles()?.forEach { it.delete() }
        val dxcVersion = run(listOf(dxc.get(), "--version")).lines().first().trim()
        val spirvCrossVersion = run(listOf(spirvCross.get(), "--revision")).lines().first().trim()
        val manifest = sortedMapOf<String, String>()
        val hlsl = sources.get().asFile.listFiles { file -> file.name.endsWith(".hlsl") }!!.sortedBy { it.name }
        for (source in hlsl) {
            val name = source.name.removeSuffix(".hlsl")
            val profile = when {
                name.endsWith(".vert") -> "vs_6_0"
                name.endsWith(".frag") -> "ps_6_0"
                name.endsWith(".comp") -> "cs_6_0"
                else -> throw GradleException("${source.name}: a shader is <name>.vert.hlsl, <name>.frag.hlsl or <name>.comp.hlsl")
            }
            val spirv = File(out, "$name.spv")
            run(listOf(dxc.get(), "-T", profile, "-E", "main", "-spirv", "-Fo", spirv.path, source.path))
            run(listOf(dxc.get(), "-T", profile, "-E", "main", "-Fo", File(out, "$name.dxil").path, source.path))
            run(listOf(spirvCross.get(), spirv.path, "--msl", "--msl-version", "20100",
                "--output", File(out, "$name.msl").path))
            manifest["$name.sha256"] = sha256(source)
        }
        val lines = listOf(
            "# Written by :render:compileShaders. Each source's SHA-256, checked by ShaderManifestTest.",
            "tools=$dxcVersion; spirv-cross $spirvCrossVersion",
        ) + manifest.map { (key, value) -> "$key=$value" }
        File(out, "shaders.properties").writeText(lines.joinToString("\n") + "\n")
        logger.lifecycle("Compiled ${hlsl.size} shaders with $dxcVersion and SPIRV-Cross $spirvCrossVersion")
    }

    private fun run(command: List<String>): String {
        val stdout = ByteArrayOutputStream()
        val stderr = ByteArrayOutputStream()
        val result = exec.exec {
            commandLine(command)
            standardOutput = stdout
            errorOutput = stderr
            isIgnoreExitValue = true
        }
        if (result.exitValue != 0) {
            throw GradleException("${command.joinToString(" ")} failed:\n$stderr")
        }
        // DXC prints its version on stderr, SPIRV-Cross on stdout.
        return stdout.toString() + stderr.toString()
    }

    private fun sha256(file: File): String =
        MessageDigest.getInstance("SHA-256").digest(withIncludes(file, mutableSetOf())).joinToString("") { "%02x".format(it) }

    // The file's bytes followed by those of each file it includes, depth first, each file once.
    private fun withIncludes(file: File, seen: MutableSet<File>): ByteArray {
        if (!seen.add(file.canonicalFile)) {
            return ByteArray(0)
        }
        var bytes = file.readBytes()
        for (match in Regex("""^\s*#include\s+"([^"]+)"""", RegexOption.MULTILINE).findAll(String(bytes))) {
            bytes += withIncludes(File(file.parentFile, match.groupValues[1]), seen)
        }
        return bytes
    }
}

// The tool named by the property, else by the environment variable, else found on the PATH; empty
// when none is, which the task reports when it runs.
fun tool(property: String, environment: String, name: String): Provider<String> = provider {
    providers.gradleProperty(property).orNull
        ?: providers.environmentVariable(environment).orNull
        ?: System.getenv("PATH").orEmpty().split(File.pathSeparator)
            .map { File(it, name) }.firstOrNull { it.canExecute() }?.path
        ?: ""
}

tasks.register<CompileShaders>("compileShaders") {
    group = "build"
    description = "Compiles src/main/shaders to SPIR-V, DXIL and MSL and records the sources' hashes."
    sources = layout.projectDirectory.dir("src/main/shaders")
    output = layout.projectDirectory.dir("src/main/resources/io/github/digitalsmile/gwent/render/shaders")
    dxc = tool("gwent.dxc", "DXC", "dxc")
    spirvCross = tool("gwent.spirvCross", "SPIRV_CROSS", "spirv-cross")
}
