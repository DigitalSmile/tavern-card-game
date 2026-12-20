package io.github.digitalsmile.tavern.app.debug;

import com.sun.management.OperatingSystemMXBean;

import java.lang.management.ManagementFactory;
import java.util.Locale;

/// CPU and resident RAM belong to the game process. GPU load is device-wide. Negative values indicate
/// unavailable counters.
record ResourceUsage(double cpuPercent, double gpuPercent, long residentBytes) {

    static final ResourceUsage UNAVAILABLE = new ResourceUsage(-1, -1, -1);
    private static final String OS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    private static final OperatingSystemMXBean CPU = ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class);

    static ResourceUsage read() {
        var ram = ProcessMemory.read(OS);
        var cpu = CPU == null ? -1 : 100 * CPU.getProcessCpuLoad();
        return new ResourceUsage(cpu, GpuLoad.read(OS), ram);
    }
}
