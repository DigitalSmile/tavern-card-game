package io.github.digitalsmile.tavern.app.debug;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.util.Optional;

import static java.lang.foreign.MemorySegment.NULL;
import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;

/// Reads the IOAccelerator driver's Device Utilization % from the IORegistry. One query covers all available GPUs.
final class MacGpuLoad {

    private static final int DEFAULT_PORT = 0;
    private static final int CF_STRING_ENCODING_UTF8 = 0x08000100;
    private static final long CF_NUMBER_INT_TYPE = 9;
    private static final Optional<MacGpuLoad> SOURCE = open();

    private final Linker linker = Linker.nativeLinker();
    private final SymbolLookup ioKit = framework("IOKit");
    private final SymbolLookup coreFoundation = framework("CoreFoundation");
    private final MethodHandle match = bind(ioKit, "IOServiceMatching", FunctionDescriptor.of(ADDRESS, ADDRESS));
    private final MethodHandle services = bind(ioKit, "IOServiceGetMatchingServices",
            FunctionDescriptor.of(JAVA_INT, JAVA_INT, ADDRESS, ADDRESS));
    private final MethodHandle next = bind(ioKit, "IOIteratorNext", FunctionDescriptor.of(JAVA_INT, JAVA_INT));
    private final MethodHandle releaseObject = bind(ioKit, "IOObjectRelease", FunctionDescriptor.of(JAVA_INT, JAVA_INT));
    private final MethodHandle property = bind(ioKit, "IORegistryEntryCreateCFProperty",
            FunctionDescriptor.of(ADDRESS, JAVA_INT, ADDRESS, ADDRESS, JAVA_INT));
    private final MethodHandle string = bind(coreFoundation, "CFStringCreateWithCString",
            FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS, JAVA_INT));
    private final MethodHandle getValue = bind(coreFoundation, "CFDictionaryGetValue",
            FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS));
    private final MethodHandle number = bind(coreFoundation, "CFNumberGetValue",
            FunctionDescriptor.of(JAVA_BYTE, ADDRESS, JAVA_LONG, ADDRESS));
    private final MethodHandle type = bind(coreFoundation, "CFGetTypeID", FunctionDescriptor.of(JAVA_LONG, ADDRESS));
    private final MethodHandle dictionaryType = bind(coreFoundation, "CFDictionaryGetTypeID",
            FunctionDescriptor.of(JAVA_LONG));
    private final MethodHandle numberType = bind(coreFoundation, "CFNumberGetTypeID", FunctionDescriptor.of(JAVA_LONG));
    private final MethodHandle release = bind(coreFoundation, "CFRelease", FunctionDescriptor.ofVoid(ADDRESS));

    private MacGpuLoad() {
    }

    static double read() {
        return SOURCE.map(MacGpuLoad::sample).orElse(-1.0);
    }

    private static Optional<MacGpuLoad> open() {
        try {
            return Optional.of(new MacGpuLoad());
        } catch (IllegalArgumentException | IllegalCallerException | LinkageError unavailable) {
            return Optional.empty();
        }
    }

    private double sample() {
        try (var arena = Arena.ofConfined()) {
            var matching = (MemorySegment) match.invokeExact(arena.allocateFrom("IOAccelerator"));
            var iteratorOut = arena.allocate(JAVA_INT);
            // IOServiceGetMatchingServices consumes the matching dictionary.
            if (matching.equals(NULL) || (int) services.invokeExact(DEFAULT_PORT, matching, iteratorOut) != 0) {
                return -1;
            }
            int iterator = iteratorOut.get(JAVA_INT, 0);
            try {
                return busiest(arena, iterator);
            } finally {
                int _ = (int) releaseObject.invokeExact(iterator);
            }
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new IllegalStateException("reading macOS GPU utilization", failure);
        }
    }

    private int busiest(Arena arena, int iterator) throws Throwable {
        var statisticsKey = (MemorySegment) string.invokeExact(NULL, arena.allocateFrom("PerformanceStatistics"),
                CF_STRING_ENCODING_UTF8);
        var utilizationKey = (MemorySegment) string.invokeExact(NULL, arena.allocateFrom("Device Utilization %"),
                CF_STRING_ENCODING_UTF8);
        try {
            if (statisticsKey.equals(NULL) || utilizationKey.equals(NULL)) {
                return -1;
            }
            var value = arena.allocate(JAVA_INT);
            int busiest = -1;
            for (int service; (service = (int) next.invokeExact(iterator)) != 0; ) {
                try {
                    busiest = Math.max(busiest, utilization(service, statisticsKey, utilizationKey, value));
                } finally {
                    int _ = (int) releaseObject.invokeExact(service);
                }
            }
            return busiest;
        } finally {
            if (!statisticsKey.equals(NULL)) {
                release.invokeExact(statisticsKey);
            }
            if (!utilizationKey.equals(NULL)) {
                release.invokeExact(utilizationKey);
            }
        }
    }

    private int utilization(int service, MemorySegment statisticsKey, MemorySegment utilizationKey, MemorySegment out)
            throws Throwable {
        var statistics = (MemorySegment) property.invokeExact(service, statisticsKey, NULL, 0);
        if (statistics.equals(NULL)) {
            return -1;
        }
        try {
            if ((long) type.invokeExact(statistics) != (long) dictionaryType.invokeExact()) {
                return -1;
            }
            var utilization = (MemorySegment) getValue.invokeExact(statistics, utilizationKey);
            if (utilization.equals(NULL) || (long) type.invokeExact(utilization) != (long) numberType.invokeExact()
                    || (byte) number.invokeExact(utilization, CF_NUMBER_INT_TYPE, out) == 0) {
                return -1;
            }
            int value = out.get(JAVA_INT, 0);
            return value >= 0 && value <= 100 ? value : -1;
        } finally {
            release.invokeExact(statistics);
        }
    }

    @SuppressWarnings("restricted")
    private static SymbolLookup framework(String name) {
        return SymbolLookup.libraryLookup("/System/Library/Frameworks/" + name + ".framework/" + name, Arena.global());
    }

    @SuppressWarnings("restricted")
    private MethodHandle bind(SymbolLookup library, String name, FunctionDescriptor descriptor) {
        return linker.downcallHandle(library.findOrThrow(name), descriptor);
    }
}
