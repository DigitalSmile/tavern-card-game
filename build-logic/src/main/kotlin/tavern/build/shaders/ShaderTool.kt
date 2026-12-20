package tavern.build.shaders

import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory
import java.io.File

/** Where the shader compilers are found. */
object ShaderTool {
    /**
     * The tool named by the Gradle property, else by the environment variable, else found on the PATH; empty
     * when none is, which [CompileShaders] reports when it runs.
     */
    fun find(providers: ProviderFactory, property: String, environment: String, name: String): Provider<String> =
        providers.gradleProperty(property)
            .orElse(providers.environmentVariable(environment))
            .orElse(providers.environmentVariable("PATH").map { onPath(it, name) })
            .orElse("")

    /** The executable [name] in the first folder of [path] that has it, or empty. */
    fun onPath(path: String, name: String): String =
        path.split(File.pathSeparator).filter { it.isNotEmpty() }
            .map { File(it, name) }.firstOrNull { it.canExecute() }?.path ?: ""
}
