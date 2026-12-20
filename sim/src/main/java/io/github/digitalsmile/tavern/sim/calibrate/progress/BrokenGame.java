package io.github.digitalsmile.tavern.sim.calibrate.progress;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;

/// A round-robin game that did not end (ADR 0147): an exception, or no result within the action cap.
/// It is left out of the tally; its seats and seed replay it.
///
/// @param first  the entrant in the first seat
/// @param second the entrant in the second seat
/// @param seed   the match's seed
/// @param cause  what broke it: the exception and where it was thrown, or the cap
public record BrokenGame(String first, String second, long seed, String cause) {

    /// Frames of the game's own code kept in a cause.
    static final int FRAMES = 3;
    private static final String OWN = "io.github.digitalsmile.tavern.";

    public BrokenGame {
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        Objects.requireNonNull(cause, "cause");
    }

    /// A game `thrown` broke: the exception and the first frames of the game's own code under it.
    public static BrokenGame of(String first, String second, long seed, RuntimeException thrown) {
        var frames = Arrays.stream(thrown.getStackTrace())
                .filter(frame -> frame.getClassName().startsWith(OWN))
                .limit(FRAMES)
                .map(frame -> frame.getClassName().substring(frame.getClassName().lastIndexOf('.') + 1) + "."
                        + frame.getMethodName() + ":" + frame.getLineNumber())
                .collect(Collectors.joining(" < "));
        return new BrokenGame(first, second, seed, thrown + (frames.isEmpty() ? "" : " at " + frames));
    }

    /// The game as a log line.
    public String line() {
        return first + " vs " + second + ", seed " + seed + ": " + cause;
    }
}
