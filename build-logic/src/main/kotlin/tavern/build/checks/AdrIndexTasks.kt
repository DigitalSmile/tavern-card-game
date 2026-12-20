package tavern.build.checks

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/** Writes the [AdrIndex] of the ADRs' folder into its README.md. */
@DisableCachingByDefault(because = "it rewrites a tracked file in place")
abstract class WriteAdrIndex : DefaultTask() {

    @get:Internal
    abstract val adrs: DirectoryProperty

    @TaskAction
    fun write() {
        val dir = adrs.get().asFile
        dir.resolve("README.md").writeText(AdrIndex.make(dir))
    }
}

/** Fails when the ADRs' README.md is not the [AdrIndex] the ADRs make. */
@CacheableTask
abstract class CheckAdrIndex : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val adrs: DirectoryProperty

    @get:OutputFile
    abstract val marker: RegularFileProperty

    @TaskAction
    fun check() {
        val dir = adrs.get().asFile
        val index = dir.resolve("README.md")
        if (!index.isFile || index.readText() != AdrIndex.make(dir)) {
            throw GradleException("docs/adr/README.md is out of date: run ./gradlew adrIndex")
        }
        marker.get().asFile.writeText("the ADRs' index is current\n")
    }
}
