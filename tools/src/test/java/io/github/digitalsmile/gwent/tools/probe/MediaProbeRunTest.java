package io.github.digitalsmile.gwent.tools.probe;

import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.tools.probe.model.MediaFacts;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Probed;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Unreadable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MediaProbeRunTest {

    @TempDir
    Path dir;

    @Test
    void probesMatchingFilesWritesTheReportAndFlagsUnreadableOnes() throws Exception {
        for (var name : List.of("1.mp4", "2.MP4", "3.webm", "bad.mp4", "notes.txt")) {
            Files.writeString(dir.resolve(name), name);
        }
        Files.createDirectory(dir.resolve("sub.mp4"));
        var out = dir.resolve("report").resolve("probe.json");
        var log = new ByteArrayOutputStream();
        var run = new MediaProbeRun(
                new MediaProbeConfig(dir, out, List.of("mp4", "webm"), Duration.ofMillis(250), 3),
                file -> file.getFileName().toString().startsWith("bad")
                        ? new Unreadable(file, "garbage")
                        : new Probed(new MediaFacts(file, 1, Optional.of(Duration.ofSeconds(20)),
                                Optional.of(Samples.h264()), Optional.of(Samples.aac()))),
                List.of(),
                new PrintStream(log, true, StandardCharsets.UTF_8));

        assertEquals(MediaProbeRun.UNREADABLE_EXIT, run.run());
        var json = JsonReader.read(out).asObject();
        assertEquals(List.of("1.mp4", "2.MP4", "3.webm", "bad.mp4"),
                json.array("probed").map(v -> v.asObject().string("file")));
        assertEquals("UNREADABLE", json.array("findings").get(0).asObject().string("deviation"));
        assertTrue(log.toString(StandardCharsets.UTF_8).contains("Probed 4 files"));
    }

    @Test
    void allReadableExitsZero() throws Exception {
        Files.writeString(dir.resolve("1.webm"), "x");
        var run = new MediaProbeRun(
                new MediaProbeConfig(dir, dir.resolve("p.json"), List.of("webm"), Duration.ZERO, 1),
                file -> new Probed(Samples.loop(file.getFileName().toString(), 20_000)),
                List.of(), new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
        assertEquals(0, run.run());
    }

    @Test
    void aMissingDirectoryIsAnError() {
        assertThrows(NoSuchFileException.class, () -> MediaProbeRun.list(dir.resolve("absent"), List.of("mp4")));
    }

    @Test
    void aProberThatThrowsMakesTheFileUnreadable() throws IOException, InterruptedException {
        Files.writeString(dir.resolve("1.mp4"), "x");
        var out = dir.resolve("p.json");
        var run = new MediaProbeRun(
                new MediaProbeConfig(dir, out, List.of("mp4"), Duration.ZERO, 1),
                _ -> {
                    throw new IllegalStateException("boom");
                },
                List.of(), new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
        assertEquals(MediaProbeRun.UNREADABLE_EXIT, run.run());
        assertTrue(JsonReader.read(out).asObject().array("probed").get(0).asObject().string("error").contains("boom"));
    }
}
