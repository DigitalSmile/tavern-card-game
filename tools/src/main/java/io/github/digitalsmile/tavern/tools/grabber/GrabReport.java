package io.github.digitalsmile.tavern.tools.grabber;

import io.github.digitalsmile.tavern.tools.grabber.manifest.ManifestEntry;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/// Summary of a run: file counts per kind and status, and the failures.
public record GrabReport(int cards, Map<String, Map<String, Long>> counts, List<ManifestEntry> failures) {

    public GrabReport {
        counts = Map.copyOf(counts);
        failures = List.copyOf(failures);
    }

    public static GrabReport of(int cards, List<ManifestEntry> entries) {
        Map<String, Map<String, Long>> counts = new TreeMap<>();
        for (var entry : entries) {
            counts.computeIfAbsent(entry.kind(), _ -> new TreeMap<>()).merge(entry.status(), 1L, Long::sum);
        }
        var failures = entries.stream().filter(e -> e.status().equals(ManifestEntry.FAILED)).toList();
        return new GrabReport(cards, counts, failures);
    }

    public long count(String kind, String status) {
        return counts.getOrDefault(kind, Map.of()).getOrDefault(status, 0L);
    }

    /// Process exit code: 0 when nothing failed; missing files (404) are not failures.
    public int exitCode() {
        return failures.isEmpty() ? 0 : 2;
    }

    public String render() {
        var sb = new StringBuilder("Summary for ").append(cards).append(" cards:\n");
        new TreeMap<>(counts).forEach((kind, byStatus) -> sb.append("  %-8s %s%n".formatted(kind, byStatus)));
        if (!failures.isEmpty()) {
            sb.append("  ").append(failures.size()).append(" failed; run again to retry them.\n");
        }
        return sb.toString();
    }
}
