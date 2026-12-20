package io.github.digitalsmile.tavern.tools.grabber;

import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Cached;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Downloaded;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Failed;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Missing;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Skipped;

import java.io.PrintStream;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.locks.ReentrantLock;

/// Throttled progress line for one phase, plus every failure as it happens.
final class Progress {

    private static final long REPORT_INTERVAL_NANOS = Duration.ofSeconds(3).toNanos();

    private final String label;
    private final int total;
    private final PrintStream log;
    private final ReentrantLock lock = new ReentrantLock();
    private int done;
    private int downloaded;
    private int cached;
    private int missing;
    private int failed;
    private long bytes;
    private long lastReport = System.nanoTime();

    Progress(String label, int total, PrintStream log) {
        this.label = label;
        this.total = total;
        this.log = log;
    }

    void step(String url, FetchResult result) {
        lock.lock();
        try {
            done++;
            switch (result) {
                case Downloaded d -> {
                    downloaded++;
                    bytes += d.bytes();
                }
                case Cached _ -> cached++;
                case Missing _ -> missing++;
                case Failed(_, var reason) -> {
                    failed++;
                    log.printf("  failed %s: %s%n", url, reason);
                }
                case Skipped _ -> {
                }
            }
            var now = System.nanoTime();
            if (done == total || now - lastReport >= REPORT_INTERVAL_NANOS) {
                lastReport = now;
                log.printf("  %-8s %d/%d  new=%d (%s) cached=%d missing=%d failed=%d%n",
                        label, done, total, downloaded, humanBytes(bytes), cached, missing, failed);
            }
        } finally {
            lock.unlock();
        }
    }

    static String humanBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        var units = "KMGT";
        var value = (double) bytes;
        var unit = -1;
        while (value >= 1024 && unit < units.length() - 1) {
            value /= 1024;
            unit++;
        }
        return String.format(Locale.ROOT, "%.1f %siB", value, units.charAt(unit));
    }
}
