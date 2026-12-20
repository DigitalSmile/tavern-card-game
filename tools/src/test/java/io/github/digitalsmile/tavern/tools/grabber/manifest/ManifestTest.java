package io.github.digitalsmile.tavern.tools.grabber.manifest;

import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Cached;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Downloaded;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Failed;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Missing;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Skipped;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ManifestTest {

    private static final URI URL = URI.create("https://cards.example/x");

    @TempDir
    Path dir;

    @Test
    void recordsEveryOutcome() {
        var manifest = Manifest.empty();
        var file = dir.resolve("f");

        assertEquals(ManifestEntry.OK, manifest.record("art", URL, "a", new Downloaded(file, 3, "abc")).status());
        assertEquals(ManifestEntry.MISSING, manifest.record("art", URL, "b", new Missing(file, 404)).status());
        assertEquals(ManifestEntry.FAILED, manifest.record("art", URL, "c", new Failed(file, "boom")).status());
        assertEquals(ManifestEntry.PLANNED, manifest.record("art", URL, "d", new Skipped(file)).status());
        assertEquals(List.of("a", "b", "c", "d"), manifest.entries().stream().map(ManifestEntry::path).toList());
    }

    @Test
    void resumedManifestKeepsDigestsOfCachedFilesAndUntouchedEntries() throws Exception {
        var file = dir.resolve("manifest.json");
        var first = Manifest.empty();
        first.record("art", URL, "art/a.jpg", new Downloaded(dir.resolve("a"), 10, "d1"));
        first.record("art", URL, "art/b.jpg", new Downloaded(dir.resolve("b"), 20, "d2"));
        first.write(file, "14.4.0");

        var second = Manifest.resume(file);
        var cached = second.record("art", URL, "art/a.jpg", new Cached(dir.resolve("a"), 10));
        second.write(file, "14.4.0");

        assertEquals("d1", cached.sha256());
        var reread = Manifest.resume(file);
        reread.record("art", URL, "art/b.jpg", new Cached(dir.resolve("b"), 20));
        assertEquals("d2", reread.entries().getFirst().sha256());
    }

    @Test
    void sizeChangeDropsTheStaleDigest() throws Exception {
        var file = dir.resolve("manifest.json");
        var first = Manifest.empty();
        first.record("art", URL, "art/a.jpg", new Downloaded(dir.resolve("a"), 10, "d1"));
        first.write(file, "v");

        var cached = Manifest.resume(file).record("art", URL, "art/a.jpg", new Cached(dir.resolve("a"), 11));

        assertEquals("", cached.sha256());
    }

    @Test
    void unreadableManifestStartsFresh() throws Exception {
        var file = dir.resolve("manifest.json");
        Files.writeString(file, "{broken");

        assertEquals(List.of(), Manifest.resume(file).entries());
    }
}
