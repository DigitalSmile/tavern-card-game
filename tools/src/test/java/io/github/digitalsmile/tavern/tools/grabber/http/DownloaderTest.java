package io.github.digitalsmile.tavern.tools.grabber.http;

import io.github.digitalsmile.tavern.tools.grabber.FakeTavernSite;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Cached;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Downloaded;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Failed;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Missing;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class DownloaderTest {

    private static final String ART = "/image/cards/assets/card/art/low/1.jpg";

    @TempDir
    Path dir;

    private FakeTavernSite site;
    private Downloader downloader;

    @BeforeEach
    void start() throws IOException {
        site = new FakeTavernSite();
        downloader = new Downloader(new Downloader.Options(2, Duration.ZERO, 2, Duration.ofMillis(1),
                Duration.ofSeconds(10), "test-agent"));
    }

    @AfterEach
    void stop() {
        downloader.close();
        site.close();
    }

    @Test
    void downloadsWithDigestAndLeavesNoTempFiles() throws Exception {
        var target = dir.resolve("a/b/1.jpg");

        var result = downloader.fetch(site.base().resolve(ART), target, false);

        var downloaded = assertInstanceOf(Downloaded.class, result);
        assertArrayEquals(FakeTavernSite.assetBody(ART), Files.readAllBytes(target));
        assertEquals(FakeTavernSite.assetBody(ART).length, downloaded.bytes());
        assertEquals(Downloader.sha256(target), downloaded.sha256());
        try (var files = Files.list(target.getParent())) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void downloadedFilesGetNormalPermissionsNotOwnerOnly() throws Exception {
        assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
        var reference = Files.createFile(dir.resolve("reference"));
        var target = dir.resolve("1.jpg");

        downloader.fetch(site.base().resolve(ART), target, false);

        assertEquals(Files.getPosixFilePermissions(reference), Files.getPosixFilePermissions(target));
    }

    @Test
    void existingFileIsCachedUnlessForced() throws Exception {
        var target = dir.resolve("1.jpg");
        Files.writeString(target, "old");

        assertInstanceOf(Cached.class, downloader.fetch(site.base().resolve(ART), target, false));
        assertEquals(0, site.requests(ART));
        assertInstanceOf(Downloaded.class, downloader.fetch(site.base().resolve(ART), target, true));
        assertEquals(1, site.requests(ART));
    }

    @Test
    void emptyLeftoverIsDownloadedAgain() throws Exception {
        var target = dir.resolve("1.jpg");
        Files.createFile(target);

        assertInstanceOf(Downloaded.class, downloader.fetch(site.base().resolve(ART), target, false));
    }

    @Test
    void notFoundIsMissingAndWritesNothing() throws Exception {
        var target = dir.resolve("p.mp4");

        var result = downloader.fetch(site.base().resolve("/video/card/premium/1002.mp4"), target, false);

        assertEquals(404, assertInstanceOf(Missing.class, result).status());
        assertFalse(Files.exists(target));
    }

    @Test
    void retriesThenSucceeds() throws Exception {
        site.failFirst(ART, 2);

        var result = downloader.fetch(site.base().resolve(ART), dir.resolve("1.jpg"), false);

        assertTrue(result.available());
        assertEquals(3, site.requests(ART));
    }

    @Test
    void givesUpAfterRetries() throws Exception {
        site.failFirst(ART, 5);

        var result = downloader.fetch(site.base().resolve(ART), dir.resolve("1.jpg"), false);

        assertTrue(assertInstanceOf(Failed.class, result).reason().contains("HTTP 503"));
        assertEquals(3, site.requests(ART));
    }

    @Test
    void optionsAreValidated() {
        assertThrows(IllegalArgumentException.class,
                () -> new Downloader.Options(0, Duration.ZERO, 0, Duration.ZERO, Duration.ofSeconds(1), "x"));
        assertThrows(IllegalArgumentException.class,
                () -> new Downloader.Options(1, Duration.ZERO, -1, Duration.ZERO, Duration.ofSeconds(1), "x"));
    }
}
