package io.github.digitalsmile.gwent.ai.tree;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/// How hard a Character thinks (game-flow 2.2, `budget`): iterations per decision, the noise `σ` on
/// every evaluation and the prior strength `λ` of its Habits, how far a line looks, with a time cap.
///
/// The cap only binds where a clock is given (the game); batches, tests and calibration count
/// iterations alone, so a seed reproduces the play.
///
/// @param iterations iterations per decision, at least 1
/// @param noise      Gaussian noise on an evaluation, in board points (`σ`)
/// @param prior      prior strength `λ`, `0` to ignore the Habits
/// @param depth      the opponent's turns a line looks past before it is valued, at least 1; [#ROUND]
///                   plays every line to the end of the round
/// @param timeCap    the longest a decision may take, if any
public record Budget(int iterations, double noise, double prior, int depth, Optional<Duration> timeCap) {

    /// A [#depth] that plays every line to the end of the round.
    public static final int ROUND = Integer.MAX_VALUE;
    /// A plain search for tests and the sim's tier 2: 800 iterations, no noise, a light prior.
    public static final Budget DEFAULT = new Budget(800, 0, 0.5);

    public Budget {
        if (iterations < 1) {
            throw new IllegalArgumentException("iterations must be positive: " + iterations);
        }
        if (!(noise >= 0) || !(prior >= 0)) {
            throw new IllegalArgumentException("noise and prior must not be negative");
        }
        if (depth < 1) {
            throw new IllegalArgumentException("depth must be positive: " + depth);
        }
        Objects.requireNonNull(timeCap, "timeCap");
        timeCap.ifPresent(cap -> {
            if (cap.isNegative() || cap.isZero()) {
                throw new IllegalArgumentException("the time cap must be positive: " + cap);
            }
        });
    }

    /// A budget that looks past the opponent's next turn, without a time cap.
    public Budget(int iterations, double noise, double prior) {
        this(iterations, noise, prior, 1, Optional.empty());
    }

    /// This budget with `cap`.
    public Budget capped(Duration cap) {
        return new Budget(iterations, noise, prior, depth, Optional.of(cap));
    }

    /// This budget with `iterations`.
    public Budget withIterations(int value) {
        return new Budget(value, noise, prior, depth, timeCap);
    }

    /// This budget with `value` as its [#depth].
    public Budget withDepth(int value) {
        return new Budget(iterations, noise, prior, value, timeCap);
    }
}
