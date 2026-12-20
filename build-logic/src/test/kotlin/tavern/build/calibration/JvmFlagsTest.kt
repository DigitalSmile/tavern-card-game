package tavern.build.calibration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class JvmFlagsTest {

    @Test
    fun flagsAreTheLinesWordsWithoutBlanks() {
        assertEquals(listOf("-Xmx8g", "-XX:StartFlightRecording=filename=/tmp/b.jfr"),
            JvmFlags.split("  -Xmx8g   -XX:StartFlightRecording=filename=/tmp/b.jfr "))
        assertEquals(listOf<String>(), JvmFlags.split(""))
    }
}
