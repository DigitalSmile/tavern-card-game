package io.github.digitalsmile.gwent.app.spike;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/// The spike's own arguments. Everything else goes to Goldberry's launcher, which reads
/// `--frames=N` (run N frames, then stop), `--size=WxH` and `--resize=WxH` and ignores the rest.
///
/// @param stress       how many extra cards float over the board (`--stress=N`), to measure the
///                     instanced draw
/// @param capture      where to write a PNG of the scene (`--capture=<file>`)
/// @param captureFrame which frame of the renderer's to capture (`--capture-frame=N`, from 1)
public record SpikeOptions(int stress, Optional<Path> capture, long captureFrame) {

    static final String STRESS = "--stress=";
    static final String CAPTURE = "--capture=";
    static final String CAPTURE_FRAME = "--capture-frame=";
    /// Late enough that the first frames' pipeline compiles and presentation changes are over.
    static final long DEFAULT_CAPTURE_FRAME = 120;

    public SpikeOptions {
        Objects.requireNonNull(capture, "capture");
        if (stress < 0) {
            throw new IllegalArgumentException("--stress takes a count of cards, not " + stress);
        }
        if (captureFrame < 1) {
            throw new IllegalArgumentException("--capture-frame counts from 1, not " + captureFrame);
        }
    }

    /// The options in `args`; for each, the last one wins.
    ///
    /// @throws IllegalArgumentException when a count is not a number
    public static SpikeOptions parse(String... args) {
        var stress = 0;
        Optional<Path> capture = Optional.empty();
        var captureFrame = DEFAULT_CAPTURE_FRAME;
        for (var arg : args) {
            if (arg.startsWith(STRESS)) {
                stress = (int) number(arg, STRESS);
            } else if (arg.startsWith(CAPTURE_FRAME)) {
                captureFrame = number(arg, CAPTURE_FRAME);
            } else if (arg.startsWith(CAPTURE)) {
                capture = Optional.of(Path.of(arg.substring(CAPTURE.length())));
            }
        }
        return new SpikeOptions(stress, capture, captureFrame);
    }

    private static long number(String arg, String prefix) {
        try {
            return Long.parseLong(arg.substring(prefix.length()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(prefix + " takes a number: " + arg, e);
        }
    }
}
