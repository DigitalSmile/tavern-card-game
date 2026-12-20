package tavern.build.checks

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.IgnoreEmptyDirectories
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Fails on the [DisabledRule]'s violations in the build's Java sources against STATUS.md. */
@CacheableTask
abstract class CheckDisabled : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    @get:IgnoreEmptyDirectories
    abstract val sources: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val status: RegularFileProperty

    /** The folder the reported paths are relative to. */
    @get:Internal
    abstract val base: DirectoryProperty

    @get:OutputFile
    abstract val marker: RegularFileProperty

    @TaskAction
    fun check() {
        val root = base.get().asFile
        val next = DisabledRule.next(status.get().asFile.readText())
        val violations = sources.files.sorted().flatMap { file ->
            val lines = file.readLines()
            DisabledRule.violations(lines, next).map { line -> "${file.relativeTo(root)}:$line: ${lines[line - 1].trim()}" }
        }
        if (violations.isNotEmpty()) {
            throw GradleException("Disabled tests must name an ADR that STATUS.md's Next names:\n" +
                violations.joinToString("\n"))
        }
        marker.get().asFile.writeText("every disabled test names an ADR in Next\n")
    }
}
