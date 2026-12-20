package io.github.digitalsmile.tavern.app.debug;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;

/// The current process's resident set (working set on Windows), in bytes.
final class ProcessMemory {

    private static final Pattern VM_RSS = Pattern.compile("(?m)^VmRSS:[ \\t]+(\\d+)[ \\t]+kB$");

    private ProcessMemory() {
    }

    static long read(String os) {
        try {
            if (os.startsWith("mac")) {
                return Mac.read();
            }
            if (os.startsWith("linux")) {
                return linuxBytes(Files.readString(Path.of("/proc/self/status")));
            }
            if (os.startsWith("windows")) {
                return Windows.read();
            }
        } catch (IOException | SecurityException | LinkageError unavailable) {
            // The platform can withhold its resident memory counter.
        }
        return -1;
    }

    static long linuxBytes(String status) {
        var rss = VM_RSS.matcher(status);
        if (!rss.find()) {
            return -1;
        }
        try {
            return Math.multiplyExact(Long.parseLong(rss.group(1)), 1024);
        } catch (ArithmeticException | NumberFormatException unavailable) {
            return -1;
        }
    }

    @SuppressWarnings("restricted")
    private static final class Mac {

        private static final int PROC_PIDTASKINFO = 4;
        // proc_taskinfo starts with the virtual and resident sizes, then four uint64_t and twelve int32_t fields.
        private static final int TASK_INFO_SIZE = 6 * Long.BYTES + 12 * Integer.BYTES;
        private static final Linker LINKER = Linker.nativeLinker();
        private static final MethodHandle PID_INFO = LINKER.downcallHandle(LINKER.defaultLookup().findOrThrow("proc_pidinfo"),
                FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_INT, JAVA_LONG, ADDRESS, JAVA_INT));

        static long read() {
            try (var arena = Arena.ofConfined()) {
                var info = arena.allocate(TASK_INFO_SIZE, JAVA_LONG.byteAlignment());
                int pid = Math.toIntExact(ProcessHandle.current().pid());
                int size = (int) PID_INFO.invokeExact(pid, PROC_PIDTASKINFO, 0L, info, TASK_INFO_SIZE);
                return size == TASK_INFO_SIZE ? info.get(JAVA_LONG, Long.BYTES) : -1;
            } catch (RuntimeException | Error failure) {
                throw failure;
            } catch (Throwable failure) {
                throw new IllegalStateException("reading macOS resident memory", failure);
            }
        }
    }

    @SuppressWarnings("restricted")
    private static final class Windows {

        // PROCESS_MEMORY_COUNTERS on Windows x64: two DWORDs and eight SIZE_Ts.
        private static final int COUNTERS_SIZE = 2 * Integer.BYTES + 8 * Long.BYTES;
        private static final int WORKING_SET_OFFSET = 2 * Integer.BYTES + Long.BYTES;
        private static final Linker LINKER = Linker.nativeLinker();
        private static final SymbolLookup KERNEL = SymbolLookup.libraryLookup("kernel32.dll", Arena.global());
        private static final MethodHandle CURRENT_PROCESS = LINKER.downcallHandle(KERNEL.findOrThrow("GetCurrentProcess"),
                FunctionDescriptor.of(ADDRESS));
        private static final MethodHandle MEMORY_INFO = LINKER.downcallHandle(KERNEL.findOrThrow("K32GetProcessMemoryInfo"),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT));

        static long read() {
            try (var arena = Arena.ofConfined()) {
                var counters = arena.allocate(COUNTERS_SIZE, JAVA_LONG.byteAlignment());
                counters.set(JAVA_INT, 0, COUNTERS_SIZE);
                var process = (MemorySegment) CURRENT_PROCESS.invokeExact();
                int success = (int) MEMORY_INFO.invokeExact(process, counters, COUNTERS_SIZE);
                return success != 0 ? counters.get(JAVA_LONG, WORKING_SET_OFFSET) : -1;
            } catch (RuntimeException | Error failure) {
                throw failure;
            } catch (Throwable failure) {
                throw new IllegalStateException("reading Windows working set", failure);
            }
        }
    }
}
