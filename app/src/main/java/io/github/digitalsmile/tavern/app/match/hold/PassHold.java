package io.github.digitalsmile.tavern.app.match.hold;

/// Space held to pass (ADR 0091): the pass is made only once the key has been held for [#SECONDS],
/// so a tap never passes a round by accident. The screen tells it when the key goes down and up,
/// on its clock in seconds; the ring shows [#progress].
public final class PassHold {

    /// How long Space is held before the round is passed.
    public static final double SECONDS = 1.0;

    private double since = Double.NaN;

    /// The key went down at `now`; a hold already running keeps its start (a repeat).
    public void press(double now) {
        if (!holding()) {
            since = now;
        }
    }

    /// The key went up, or the pass was made: no hold.
    public void release() {
        since = Double.NaN;
    }

    /// Whether the key is being held.
    public boolean holding() {
        return !Double.isNaN(since);
    }

    /// How far the hold has come at `now`, 0 to 1; 0 without a hold.
    public double progress(double now) {
        return holding() ? Math.clamp((now - since) / SECONDS, 0, 1) : 0;
    }

    /// Whether the hold has lasted [#SECONDS] at `now`: the pass is due.
    public boolean due(double now) {
        return holding() && now - since >= SECONDS - 1e-6;
    }
}
