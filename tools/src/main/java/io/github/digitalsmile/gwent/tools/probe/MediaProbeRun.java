package io.github.digitalsmile.gwent.tools.probe;

import dev.goldberry.media.MediaException;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.tools.probe.analysis.OutlierFinder;
import io.github.digitalsmile.gwent.tools.probe.goldberry.GoldberryProber;
import io.github.digitalsmile.gwent.tools.probe.model.MediaProber;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Unreadable;
import io.github.digitalsmile.gwent.tools.probe.report.ProbeReport;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/// `gwent-tools probe-media`: probes a directory, finds outliers, writes the JSON report and
/// prints a summary.
public final class MediaProbeRun {

    /// Exit status when at least one file could not be read.
    public static final int UNREADABLE_EXIT = 2;

    private final MediaProbeConfig config;
    private final MediaProber prober;
    private final List<String> decoderProviders;
    private final PrintStream log;

    public MediaProbeRun(MediaProbeConfig config, MediaProber prober, List<String> decoderProviders, PrintStream log) {
        this.config = config;
        this.prober = prober;
        this.decoderProviders = List.copyOf(decoderProviders);
        this.log = log;
    }

    /// A run over Goldberry's probe.
    ///
    /// @throws IOException when FFmpeg's libraries cannot be loaded
    public static MediaProbeRun withGoldberry(MediaProbeConfig config, PrintStream log) throws IOException {
        try {
            var prober = new GoldberryProber();
            return new MediaProbeRun(config, prober, prober.capabilities().providers(), log);
        } catch (MediaException e) {
            throw new IOException(e.error().message(), e);
        }
    }

    public int run() throws IOException, InterruptedException {
        var files = list(config.dir(), config.extensions());
        var outcomes = probeAll(files);
        var analysis = new OutlierFinder(config.tolerance()).analyse(outcomes);
        var report = new ProbeReport(config.dir(), analysis);
        JsonWriter.writeFile(config.out(), report.json(decoderProviders));
        log.print(report.text());
        log.printf("Report: %s%n", config.out().toAbsolutePath());
        return analysis.unreadable() > 0 ? UNREADABLE_EXIT : 0;
    }

    /// Regular files directly in `dir` with one of `extensions`, in name order.
    static List<Path> list(Path dir, List<String> extensions) throws IOException {
        if (!Files.isDirectory(dir)) {
            throw new NoSuchFileException(dir.toString(), null, "not a directory");
        }
        try (var entries = Files.list(dir)) {
            return entries
                    .filter(Files::isRegularFile)
                    .filter(f -> extensions.contains(extension(f)))
                    .sorted()
                    .toList();
        }
    }

    private static String extension(Path file) {
        var name = file.getFileName().toString();
        var dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /// Probes on platform threads: the FFmpeg calls are blocking native downcalls, which would
    /// hold a virtual thread's carrier anyway.
    private List<ProbeOutcome> probeAll(List<Path> files) throws InterruptedException {
        var tasks = files.stream().<Callable<ProbeOutcome>>map(f -> () -> prober.probe(f)).toList();
        var outcomes = new ArrayList<ProbeOutcome>(files.size());
        try (var pool = Executors.newFixedThreadPool(config.concurrency())) {
            var futures = pool.invokeAll(tasks);
            for (var i = 0; i < futures.size(); i++) {
                outcomes.add(outcome(files.get(i), futures.get(i)));
            }
        }
        return outcomes;
    }

    private static ProbeOutcome outcome(Path file, Future<ProbeOutcome> future) throws InterruptedException {
        try {
            return future.get();
        } catch (ExecutionException e) {
            return new Unreadable(file, "probe failed: " + e.getCause());
        }
    }
}
