package tavern.build.checks

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.IgnoreEmptyDirectories
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Fails on the [ImportRule]'s violations in a project's Java sources; up to date while the sources are. */
@CacheableTask
abstract class CheckImports : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    @get:IgnoreEmptyDirectories
    abstract val sources: ConfigurableFileCollection

    /** The folder the reported paths are relative to. */
    @get:Internal
    abstract val base: DirectoryProperty

    /** Written when the sources pass, so the task has an output to cache. */
    @get:OutputFile
    abstract val marker: RegularFileProperty

    @TaskAction
    fun check() {
        val root = base.get().asFile
        val files = sources.files.sorted()
        val violations = files.flatMap { file ->
            val lines = file.readLines()
            ImportRule.violations(lines).map { line -> "${file.relativeTo(root)}:$line: ${lines[line - 1].trim()}" }
        }
        if (violations.isNotEmpty()) {
            throw GradleException("Inline fully qualified names, use imports:\n" + violations.joinToString("\n"))
        }
        marker.get().asFile.writeText("${files.size} files use imports\n")
    }
}
