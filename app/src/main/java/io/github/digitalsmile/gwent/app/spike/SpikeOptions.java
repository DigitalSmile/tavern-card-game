package io.github.digitalsmile.gwent.app.spike;

/// The spike's own arguments. Everything else goes to Goldberry's launcher, which reads
/// `--frames=N` (run N frames, then stop), `--size=WxH`, `--resize=WxH` and `--capture=<png>` (the
/// composited last frame of a `--frames` run; ADR 0047) and ignores the rest.
///
/// @param stress how many extra cards float over the board (`--stress=N`), to measure the
///               instanced draw
public record SpikeOptions(int stress) {

    static final String STRESS = "--stress=";

    public SpikeOptions {
        if (stress < 0) {
            throw new IllegalArgumentException("--stress takes a count of cards, not " + stress);
        }
    }

    /// The options in `args`; for each, the last one wins.
    ///
    /// @throws IllegalArgumentException when a count is not a number
    public static SpikeOptions parse(String... args) {
        var stress = 0;
        for (var arg : args) {
            if (arg.startsWith(STRESS)) {
                stress = (int) number(arg, STRESS);
            }
        }
        return new SpikeOptions(stress);
    }

    private static long number(String arg, String prefix) {
        try {
            return Long.parseLong(arg.substring(prefix.length()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(prefix + " takes a number: " + arg, e);
        }
    }
}
