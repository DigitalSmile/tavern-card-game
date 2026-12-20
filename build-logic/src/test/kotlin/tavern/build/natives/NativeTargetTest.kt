package tavern.build.natives

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NativeTargetTest {

    @Test
    fun theTargetOfEachPlatform() {
        assertEquals("linux-x64", NativeTarget.of("Linux", "amd64"))
        assertEquals("linux-aarch64", NativeTarget.of("Linux", "aarch64"))
        assertEquals("macos-aarch64", NativeTarget.of("Mac OS X", "aarch64"))
        assertEquals("macos-aarch64", NativeTarget.of("Mac OS X", "arm64"))
        assertEquals("windows-x64", NativeTarget.of("Windows 11", "amd64"))
    }

    @Test
    fun onlyMacDesktopLaunchesUseTheFirstThread() {
        assertEquals(listOf("-XstartOnFirstThread"), NativeTarget.desktopJvmArgs("macos-aarch64"))
        assertEquals(emptyList<String>(), NativeTarget.desktopJvmArgs("linux-x64"))
        assertEquals(emptyList<String>(), NativeTarget.desktopJvmArgs("linux-aarch64"))
        assertEquals(emptyList<String>(), NativeTarget.desktopJvmArgs("windows-x64"))
    }

    @Test
    fun theMediaClassifierUsesTheNativesPrefix() {
        assertEquals("natives-" + NativeTarget.current, NativeTarget.media)
    }
}
