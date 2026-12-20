package tavern.build.calibration

import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property

/** What the calibration bundle (ADR 0107) holds beside the jars and the dump (`calibrationBundle { }`). */
abstract class CalibrationBundleExtension {
    /** The roster's data, copied editable into the bundle's roster/. */
    abstract val roster: DirectoryProperty

    /** The runners (calibrate.cmd, .ps1, .sh), copied to the bundle's top. */
    abstract val runners: DirectoryProperty

    /** The class `calibrate` runs. */
    abstract val mainClass: Property<String>
}
