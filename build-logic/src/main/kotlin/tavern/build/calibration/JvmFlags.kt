package tavern.build.calibration

import org.gradle.api.provider.ProviderFactory

/** Extra JVM flags for the headless runs, e.g. a JFR profile: -PbatchJvmArgs='-XX:StartFlightRecording=...'. */
object JvmFlags {
    const val PROPERTY = "batchJvmArgs"

    /** The flags of the `batchJvmArgs` Gradle property, none when it is not set. */
    fun of(providers: ProviderFactory): List<String> =
        providers.gradleProperty(PROPERTY).map(::split).getOrElse(listOf())

    /** The flags of a space-separated line. */
    fun split(line: String): List<String> = line.split(' ').filter(String::isNotBlank)
}
