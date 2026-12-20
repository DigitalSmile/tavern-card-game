package io.github.digitalsmile.tavern.tools.grabber.manifest;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Cached;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Downloaded;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Failed;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Missing;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Skipped;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/// Thread-safe record of every file of a run, merged with the previous run's manifest so that
/// digests survive resumed runs (a cached file is not re-hashed).
public final class Manifest {

    private final Map<String, ManifestEntry> entries = new ConcurrentHashMap<>();
    private final Map<String, ManifestEntry> previous;

    private Manifest(Map<String, ManifestEntry> previous) {
        this.previous = previous;
    }

    public static Manifest empty() {
        return new Manifest(Map.of());
    }

    /// Loads `file` as the previous state; a missing or unreadable file starts fresh.
    public static Manifest resume(Path file) {
        if (!Files.isRegularFile(file)) {
            return empty();
        }
        try {
            var previous = new ConcurrentHashMap<String, ManifestEntry>();
            for (var value : JsonReader.read(file).asObject().array("files").values()) {
                var entry = ManifestEntry.fromJson(value.asObject());
                previous.put(entry.path(), entry);
            }
            return new Manifest(previous);
        } catch (IOException | RuntimeException _) {
            return empty();
        }
    }

    /// Records `result` for `url` and returns the entry.
    public ManifestEntry record(String kind, URI url, String relativePath, FetchResult result) {
        return record(kind, url, relativePath, result, "");
    }

    /// Records `result` for `url`; `note` is kept as the detail of a successful entry, e.g. that a
    /// smaller size stood in for a missing largest one.
    public ManifestEntry record(String kind, URI url, String relativePath, FetchResult result, String note) {
        var entry = switch (result) {
            case Downloaded(_, var bytes, var sha) -> new ManifestEntry(kind, url.toString(), relativePath, ManifestEntry.OK, bytes, sha, note);
            case Cached(_, var bytes) -> {
                var known = previous.get(relativePath);
                var sha = known != null && known.bytes() == bytes ? known.sha256() : "";
                yield new ManifestEntry(kind, url.toString(), relativePath, ManifestEntry.OK, bytes, sha, note);
            }
            case Missing(_, var status) -> new ManifestEntry(kind, url.toString(), relativePath, ManifestEntry.MISSING, 0, "", "HTTP " + status);
            case Failed(_, var reason) -> new ManifestEntry(kind, url.toString(), relativePath, ManifestEntry.FAILED, 0, "", reason);
            case Skipped _ -> new ManifestEntry(kind, url.toString(), relativePath, ManifestEntry.PLANNED, 0, "", "");
        };
        entries.put(relativePath, entry);
        return entry;
    }

    public List<ManifestEntry> entries() {
        var list = new ArrayList<>(entries.values());
        list.sort(Comparator.comparing(ManifestEntry::path));
        return list;
    }

    /// Writes this run's entries plus previous entries that were not touched in this run
    /// (a run restricted to some cards or kinds must not forget the rest).
    public void write(Path file, String gameVersion) throws IOException {
        var merged = new TreeMap<String, ManifestEntry>(previous);
        merged.putAll(entries);
        var files = new ArrayList<JsonValue>();
        merged.values().forEach(e -> files.add(e.toJson()));
        JsonWriter.writeFile(file, JsonObject.builder()
                .put("schema", 1)
                .put("gameVersion", gameVersion)
                .put("files", new JsonArray(files))
                .build());
    }
}
