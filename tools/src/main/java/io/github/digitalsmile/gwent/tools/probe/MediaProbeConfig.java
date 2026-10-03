package io.github.digitalsmile.gwent.tools.probe;

import io.github.digitalsmile.gwent.tools.cli.Args;
import io.github.digitalsmile.gwent.tools.cli.UsageException;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/// Settings of a `probe-media` run.
///
/// @param dir         directory to probe (not recursive)
/// @param out         JSON report to write
/// @param extensions  file extensions to probe, lower case, without the dot
/// @param tolerance   allowed distance of a duration from the median
/// @param concurrency files probed at once
public record MediaProbeConfig(Path dir, Path out, List<String> extensions, Duration tolerance, int concurrency) {

    private static final Set<String> OPTIONS = Set.of("dir", "out", "extensions", "tolerance-ms", "concurrency");

    public MediaProbeConfig {
        extensions = extensions.stream().map(e -> e.toLowerCase(Locale.ROOT)).toList();
        if (extensions.isEmpty()) {
            throw new UsageException("--extensions must not be empty");
        }
        if (tolerance.isNegative()) {
            throw new UsageException("--tolerance-ms must not be negative");
        }
        if (concurrency < 1) {
            throw new UsageException("--concurrency must be at least 1");
        }
    }

    public static MediaProbeConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, Set.of());
        return new MediaProbeConfig(
                args.path("dir").orElse(Path.of("dump", "premium")),
                args.path("out").orElse(Path.of("dump", "probe", "premium.json")),
                args.list("extensions", List.of("mp4", "webm")),
                args.millis("tolerance-ms", Duration.ofMillis(250)),
                args.integer("concurrency", Math.max(1, Runtime.getRuntime().availableProcessors())));
    }

    public static String usage() {
        return """
                Usage: gwent-tools probe-media [options]

                Probes every media file of a directory with Goldberry's MediaProbe (container
                headers only, nothing is decoded) and reports codecs, sizes, durations, files that
                need a transcode to royalty-free codecs, and outliers against the most common
                format and the median duration (plan M0, Spike C).

                  --dir <dir>            directory to probe (default: ./dump/premium)
                  --out <file>           JSON report (default: ./dump/probe/premium.json)
                  --extensions <list>    file extensions (default: mp4,webm)
                  --tolerance-ms <ms>    allowed distance from the median duration (default: 250)
                  --concurrency <n>      files probed at once (default: CPU count)

                Exit status: 0 when every file was read, 2 when some were unreadable.
                """;
    }
}
