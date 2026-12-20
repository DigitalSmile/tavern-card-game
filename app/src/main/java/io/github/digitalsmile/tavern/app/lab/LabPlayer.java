package io.github.digitalsmile.tavern.app.lab;

/// The VFX lab's playback (ADR 0071; design system 6.5: "timeline scrub, loop, slow motion"): a
/// virtual clock the lab's scene runs on, and where in the effect it is.
///
/// The virtual clock never goes back: playing it runs at [#rate] times the real one, paused it
/// stands still. An effect starts at a virtual time; scrubbing to a point of it starts it again that
/// far in the past, so the scene shows it there at once. Every method takes the real time in
/// seconds, so the player is the same whatever the host's clock.
public final class LabPlayer {

    /// The slow-motion rates the lab offers.
    public static final double[] RATES = {0.25, 0.5, 1};
    /// How long the timeline runs past the effect's last layer.
    public static final double TAIL = 0.4;

    private double rate = 1;
    private boolean playing = true;
    private boolean loop = true;
    private double virtualAt;
    private double realAt;
    private double start;
    private double length = TAIL;

    /// A player at virtual time 0 at `real`, playing.
    public LabPlayer(double real) {
        realAt = real;
    }

    /// The virtual time at `real`.
    public double now(double real) {
        return virtualAt + (playing ? Math.max(0, real - realAt) * rate : 0);
    }

    /// The virtual time the effect started at.
    public double start() {
        return start;
    }

    /// How long the timeline is, in seconds of the effect.
    public double length() {
        return length;
    }

    /// Where in the effect it is at `real`, 0 to [#length].
    public double position(double real) {
        return Math.clamp(now(real) - start, 0, length);
    }

    public boolean playing() {
        return playing;
    }

    public boolean loop() {
        return loop;
    }

    public double rate() {
        return rate;
    }

    /// Starts an effect of `effectLength` seconds now; the timeline runs [#TAIL] past it.
    public void restart(double real, double effectLength) {
        anchor(real);
        start = virtualAt;
        length = Math.max(0, effectLength) + TAIL;
    }

    /// Moves to `position` of the effect (clamped to the timeline) and pauses there; the effect
    /// starts again that far back.
    public void scrub(double real, double position) {
        anchor(real);
        playing = false;
        start = virtualAt - Math.clamp(position, 0, length);
    }

    public void play(double real) {
        anchor(real);
        if (now(real) - start >= length) {
            start = virtualAt;
        }
        playing = true;
    }

    public void pause(double real) {
        anchor(real);
        playing = false;
    }

    /// Plays at `value` times the real clock from `real` on.
    ///
    /// @throws IllegalArgumentException when `value` is not above 0
    public void rate(double real, double value) {
        if (!(value > 0)) {
            throw new IllegalArgumentException("a rate of " + value);
        }
        anchor(real);
        rate = value;
    }

    public void loop(boolean value) {
        loop = value;
    }

    /// What has to happen at `real`: past the end of the timeline, a looping player starts the
    /// effect again (true: replay it) and another stops at the end.
    public boolean tick(double real) {
        if (!playing || now(real) - start < length) {
            return false;
        }
        if (loop) {
            restart(real, length - TAIL);
            return true;
        }
        anchor(real);
        playing = false;
        virtualAt = Math.max(virtualAt, start + length);
        return false;
    }

    private void anchor(double real) {
        virtualAt = now(real);
        realAt = real;
    }
}
