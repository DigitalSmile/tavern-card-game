package tavern.build.shaders

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject

/**
 * Compiles HLSL into the three formats SDL_GPU takes (ADR 0038): SPIR-V (Vulkan) and DXIL (Direct3D 12) by DXC,
 * and MSL (Metal) by SPIRV-Cross from the SPIR-V. A shader is `<name>.vert.hlsl`, `<name>.frag.hlsl` or
 * `<name>.comp.hlsl`. Beside the bytecode it writes shaders.properties with each source's SHA-256, taken over the
 * source followed by the files it includes (`.hlsli`, ADR 0052), which ShaderManifestTest checks.
 */
@DisableCachingByDefault(because = "the output is committed, and the tools are not inputs Gradle can track")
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
        for ((tool, value) in listOf("dxc (-Ptavern.dxc, \$DXC)" to dxc.get(),
                "spirv-cross (-Ptavern.spirvCross, \$SPIRV_CROSS)" to spirvCross.get())) {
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
            val profile = ShaderProfile.of(name)
                ?: throw GradleException("${source.name}: a shader is <name>.vert.hlsl, <name>.frag.hlsl or <name>.comp.hlsl")
            val spirv = File(out, "$name.spv")
            run(listOf(dxc.get(), "-T", profile, "-E", "main", "-spirv", "-Fo", spirv.path, source.path))
            run(listOf(dxc.get(), "-T", profile, "-E", "main", "-Fo", File(out, "$name.dxil").path, source.path))
            val metal = metalInput(name, profile, source, spirv)
            run(listOf(spirvCross.get(), metal.path, "--msl", "--msl-version", "20100", "--msl-decoration-binding",
                "--output", File(out, "$name.msl").path))
            manifest["$name.sha256"] = ShaderHash.of(source)
        }
        val lines = listOf(
            "# Written by :render:compileShaders. Each source's SHA-256, checked by ShaderManifestTest.",
            "tools=$dxcVersion; spirv-cross $spirvCrossVersion",
        ) + manifest.map { (key, value) -> "$key=$value" }
        File(out, "shaders.properties").writeText(lines.joinToString("\n") + "\n")
        logger.lifecycle("Compiled ${hlsl.size} shaders with $dxcVersion and SPIRV-Cross $spirvCrossVersion")
    }

    /**
     * Sampled textures and their samplers use their HLSL slot on Metal. SDL puts uniform and storage
     * buffers in one Metal index space, with uniforms first. Both particle shaders have one uniform
     * at b0 and one storage buffer. Shift the latter for Metal while keeping the Vulkan sets intact.
     */
    private fun metalInput(name: String, profile: String, source: File, spirv: File): File {
        val shift = when (name) {
            "particle.vert" -> listOf("-fvk-t-shift", "1", "0")
            "particle_sim.comp" -> listOf("-fvk-u-shift", "1", "1")
            else -> return spirv
        }
        val metal = File(temporaryDir, "$name.metal.spv")
        run(listOf(dxc.get(), "-T", profile, "-E", "main", "-spirv") + shift + listOf("-Fo", metal.path, source.path))
        return metal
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
}

/** DXC's target profile of a shader by its name's stage suffix, or null when it has none. */
object ShaderProfile {
    fun of(name: String): String? = when {
        name.endsWith(".vert") -> "vs_6_0"
        name.endsWith(".frag") -> "ps_6_0"
        name.endsWith(".comp") -> "cs_6_0"
        else -> null
    }
}

/** A shader source's SHA-256 over its bytes followed by those of each file it includes, depth first, each once. */
object ShaderHash {
    private val include = Regex("""^\s*#include\s+"([^"]+)"""", RegexOption.MULTILINE)

    fun of(file: File): String =
        MessageDigest.getInstance("SHA-256").digest(withIncludes(file, mutableSetOf())).joinToString("") { "%02x".format(it) }

    private fun withIncludes(file: File, seen: MutableSet<File>): ByteArray {
        if (!seen.add(file.canonicalFile)) {
            return ByteArray(0)
        }
        var bytes = file.readBytes()
        for (match in include.findAll(String(bytes))) {
            bytes += withIncludes(File(file.parentFile, match.groupValues[1]), seen)
        }
        return bytes
    }
}
