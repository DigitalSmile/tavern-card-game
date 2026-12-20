package io.github.digitalsmile.tavern.app.debug;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProcessMemoryTest {

    @Test
    void linuxConvertsTheResidentSizeFromKiBToBytes() {
        assertEquals(20L << 20, ProcessMemory.linuxBytes("VmPeak:\t81920 kB\nVmRSS:\t20480 kB\nVmSwap:\t32 kB\n"));
        assertEquals(-1, ProcessMemory.linuxBytes("VmSize:\t81920 kB\n"));
        assertEquals(-1, ProcessMemory.linuxBytes("VmRSS:\t999999999999999999 kB\n"));
    }

    @Test
    @EnabledOnOs({OS.MAC, OS.LINUX, OS.WINDOWS})
    void readsTheCurrentProcessResidentMemory() {
        assertTrue(ProcessMemory.read(System.getProperty("os.name").toLowerCase(Locale.ROOT)) > 0);
    }
}
