package io.github.digitalsmile.tavern.tools.premium.encode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/// [Encoder] over the `ffmpeg` executable. Encoding is outside Goldberry's scope (its media module
/// decodes and plays, ADR 0016), so the offline baker runs the system FFmpeg with libvpx,
/// SVT-AV1 and libopus. Output goes to a `.part` file first and is moved into place when FFmpeg
/// succeeds, so an interrupted run leaves no half-written stream behind.
public final class FfmpegEncoder implements Encoder {

    /// Characters of FFmpeg's error output kept in an exception message.
    static final int ERROR_TAIL = 2_000;

    private final String executable;

    /// @param executable `ffmpeg`, or a path to it
    public FfmpegEncoder(String executable) {
        this.executable = executable;
    }

    @Override
    public void encode(Path source, StreamProfile profile, Path target) throws IOException {
        var part = target.resolveSibling(target.getFileName() + ".part");
        run(FfmpegCommand.arguments(executable, source, profile, part));
        Files.move(part, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static void run(List<String> command) throws IOException {
        var process = new ProcessBuilder(command).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        var errors = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
        int status;
        try {
            status = process.waitFor();
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while encoding", e);
        }
        if (status != 0) {
            var tail = errors.length() > ERROR_TAIL ? errors.substring(errors.length() - ERROR_TAIL) : errors;
            throw new IOException("ffmpeg exited with " + status + ": " + tail.strip());
        }
    }
}
