package tavern.build.data

import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.IgnoreEmptyDirectories
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.process.CommandLineArgumentProvider

/**
 * The system properties that name the game's data to a JVM (`-Dtavern.data`, `-Dtavern.assets`, `-Dtavern.art`).
 * The paths are not inputs, the files are: data.json's content, and the pictures when the tests read them, so a
 * cached test result follows what the files hold, not where they are.
 */
abstract class GameDataArguments : CommandLineArgumentProvider {

    @get:Internal
    abstract val data: RegularFileProperty

    @get:Internal
    abstract val assets: DirectoryProperty

    @get:Internal
    abstract val art: DirectoryProperty

    /** data.json, absent on a machine without the dump. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val dataContent: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    @get:IgnoreEmptyDirectories
    abstract val pictures: ConfigurableFileCollection

    override fun asArguments(): List<String> = listOf(
        "-Dtavern.data=${data.get().asFile.path}",
        "-Dtavern.assets=${assets.get().asFile.path}",
        "-Dtavern.art=${art.get().asFile.path}",
    )
}
