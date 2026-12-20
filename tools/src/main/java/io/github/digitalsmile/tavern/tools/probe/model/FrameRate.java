package io.github.digitalsmile.tavern.tools.probe.model;

import java.util.Locale;

/// Frames per second as the container states it, `num / den` (`60/1`, `30000/1001`).
public record FrameRate(int num, int den) {

    public FrameRate {
        if (num <= 0 || den <= 0) {
            throw new IllegalArgumentException("frame rate " + num + "/" + den + " is not positive");
        }
    }

    public double perSecond() {
        return num / (double) den;
    }

    /// The frame period, for comparison with WebM's whole-nanosecond DefaultDuration.
    public double nanosPerFrame() {
        return 1_000_000_000.0 * den / num;
    }

    /// A WebM transcode can round or truncate the source's period by less than one nanosecond.
    public boolean matches(FrameRate other) {
        return Math.abs(nanosPerFrame() - other.nanosPerFrame()) < 1;
    }

    /// `60 fps`, `29.97 fps`.
    public String label() {
        return den == 1 ? num + " fps" : String.format(Locale.ROOT, "%.2f fps", perSecond());
    }

    /// `60/1`, as FFmpeg writes it.
    @Override
    public String toString() {
        return num + "/" + den;
    }
}
