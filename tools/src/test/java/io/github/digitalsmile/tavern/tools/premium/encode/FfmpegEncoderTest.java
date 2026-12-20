package io.github.digitalsmile.tavern.tools.premium.encode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Runs the encoder against stand-in `ffmpeg` scripts: the process handling, not FFmpeg.
@EnabledOnOs({OS.LINUX, OS.MAC})
class FfmpegEncoderTest {

    @TempDir
    Path dir;

    @Test
    void aSuccessfulRunMovesThePartFileIntoPlace() throws IOException {
        // the stand-in writes its last argument, the .part file
        var ffmpeg = script("for last; do :; done; printf baked > \"$last\"");
        var target = dir.resolve("1-board.webm");
        new FfmpegEncoder(ffmpeg.toString()).encode(dir.resolve("1.mp4"), StreamProfile.BOARD, target);
        assertEquals("baked", Files.readString(target));
        assertFalse(Files.exists(dir.resolve("1-board.webm.part")));
    }

    @Test
    void aFailedRunReportsFfmpegsErrorsAndLeavesNoTarget() throws IOException {
        var ffmpeg = script("echo 'Unknown encoder libsvtav1' >&2; exit 8");
        var target = dir.resolve("1-inspect.webm");
        var error = assertThrows(IOException.class,
                () -> new FfmpegEncoder(ffmpeg.toString()).encode(dir.resolve("1.mp4"), StreamProfile.INSPECT, target));
        assertTrue(error.getMessage().contains("exited with 8"), error.getMessage());
        assertTrue(error.getMessage().contains("Unknown encoder libsvtav1"), error.getMessage());
        assertFalse(Files.exists(target));
    }

    @Test
    void aMissingExecutableIsAnIoError() {
        assertThrows(IOException.class, () -> new FfmpegEncoder(dir.resolve("absent").toString())
                .encode(dir.resolve("1.mp4"), StreamProfile.BOARD, dir.resolve("1-board.webm")));
    }

    private Path script(String body) throws IOException {
        var file = dir.resolve("ffmpeg");
        Files.writeString(file, "#!/bin/sh\n" + body + "\n");
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rwx------"));
        return file;
    }
}
