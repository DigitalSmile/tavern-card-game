package io.github.digitalsmile.tavern.app.debug;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;

/// Device-wide utilization from OS or driver counters, expressed as a percentage.
final class GpuLoad {

    private static final Duration COMMAND_TIMEOUT = Duration.ofSeconds(3);
    private static final int MAX_OUTPUT_BYTES = 1 << 20;
    private static final Pattern CSV_FIELD = Pattern.compile("\"([^\"]*)\"");
    private static final Pattern WINDOWS_ENGINE = Pattern.compile(
            "\\\\GPU Engine\\(pid_\\d+_(luid_[^)]*?_phys_\\d+_eng_\\d+)_engtype_[^)]*\\)\\\\Utilization Percentage$",
            Pattern.CASE_INSENSITIVE);

    private GpuLoad() {
    }

    static double read(String os) {
        if (os.startsWith("mac")) {
            return MacGpuLoad.read();
        }
        if (os.startsWith("linux")) {
            double drm = drmLoad(Path.of("/sys/class/drm"));
            return Files.exists(Path.of("/proc/driver/nvidia/version")) ? Math.max(drm, nvidiaLoad()) : drm;
        }
        if (os.startsWith("windows")) {
            var typeperf = Path.of(System.getenv().getOrDefault("SystemRoot", "C:\\Windows"), "System32", "typeperf.exe");
            double engines = windowsLoad(command(typeperf.toString(), "\\GPU Engine(*)\\Utilization Percentage", "-sc", "1"));
            return engines >= 0 ? engines : nvidiaLoad();
        }
        return -1;
    }

    static double drmLoad(Path drm) {
        double load = -1;
        try (var cards = Files.newDirectoryStream(drm, "card[0-9]*")) {
            for (var card : cards) {
                var counter = card.resolve("device/gpu_busy_percent");
                if (Files.isReadable(counter)) {
                    try {
                        load = Math.max(load, percent(Files.readString(counter)));
                    } catch (IOException unavailable) {
                        // A device can disappear between enumeration and sampling.
                    }
                }
            }
        } catch (IOException | SecurityException unavailable) {
            // The driver or sandbox can omit the DRM counters.
        }
        return load;
    }

    private static double nvidiaLoad() {
        return nvidiaLoad(command("nvidia-smi", "--query-gpu=utilization.gpu", "--format=csv,noheader,nounits"));
    }

    static double nvidiaLoad(String csv) {
        return csv.lines().mapToDouble(GpuLoad::percent).max().orElse(-1);
    }

    static double windowsLoad(String csv) {
        List<String> header = List.of();
        for (var line : csv.lines().toList()) {
            var fields = CSV_FIELD.matcher(line).results().map(match -> match.group(1)).toList();
            if (fields.isEmpty()) {
                continue;
            }
            if (fields.getFirst().startsWith("(PDH-CSV")) {
                header = fields;
            } else if (header.size() > 1 && fields.size() == header.size()) {
                return busiestEngine(header, fields);
            }
        }
        return -1;
    }

    private static double busiestEngine(List<String> header, List<String> values) {
        var engines = new HashMap<String, Double>();
        for (int index = 1; index < header.size(); index++) {
            var name = WINDOWS_ENGINE.matcher(header.get(index));
            double load = percent(values.get(index));
            if (name.find() && load >= 0) {
                // Sum the users of each physical engine before choosing the busiest engine.
                engines.merge(name.group(1), load, Double::sum);
            }
        }
        return Math.min(100, engines.values().stream().mapToDouble(Double::doubleValue).max().orElse(-1));
    }

    private static double percent(String value) {
        try {
            double percent = Double.parseDouble(value.strip().replace(',', '.'));
            return percent >= 0 && percent <= 100 ? percent : -1;
        } catch (NumberFormatException unavailable) {
            return -1;
        }
    }

    private static String command(String... arguments) {
        try {
            var process = new ProcessBuilder(arguments).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            // Drain the pipe while the command runs so a large counter list can't block its exit.
            var read = new FutureTask<>(() -> {
                try (var stdout = process.getInputStream()) {
                    return new String(stdout.readNBytes(MAX_OUTPUT_BYTES), UTF_8);
                }
            });
            Thread.ofVirtual().start(read);
            try {
                if (process.waitFor(COMMAND_TIMEOUT) && process.exitValue() == 0) {
                    return read.get(COMMAND_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
                }
            } finally {
                if (process.isAlive()) {
                    process.destroyForcibly();
                }
                read.cancel(true);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (IOException | ExecutionException | TimeoutException | SecurityException unavailable) {
            // Optional driver tools or counters may be missing or unreachable.
        }
        return "";
    }
}
