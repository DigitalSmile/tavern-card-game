package io.github.digitalsmile.gwent.app;

import io.github.digitalsmile.gwent.ai.agent.Tier;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

/// The game's own arguments. Everything else goes to Goldberry's launcher (`--frames=N`,
/// `--size=WxH`) or, with `--spike`, to Spike A.
///
/// @param spike  run M0 Spike A's demo board instead of a match (`--spike`)
/// @param seed   the first match's seed (`--seed=N`); a fresh one per run without it
/// @param tier   the opponent (`--ai=lookahead|1|random|0`), tier 1 by default
/// @param aiPace how long an opponent's search takes at least (`--ai-pace=MS`); none by default, the
///               timeline shows the move (ADR 0044)
/// @param speed  the animation speed setting (`--speed=1|1.5|2`, design system 1.3)
/// @param autoplay an agent plays the human's seat too (`--autoplay`): a match that plays itself
/// @param capture  where to write a PNG of the scene (`--capture=<file>`)
/// @param captureFrame which frame of the renderer's to capture (`--capture-frame=N`, from 1)
public record GameOptions(boolean spike, OptionalLong seed, Tier tier, Duration aiPace, double speed, boolean autoplay,
                          Optional<Path> capture, long captureFrame) {

    static final String SPIKE = "--spike";
    static final String SEED = "--seed=";
    static final String AI = "--ai=";
    static final String AI_PACE = "--ai-pace=";
    static final Duration DEFAULT_AI_PACE = Duration.ZERO;
    static final String SPEED = "--speed=";
    static final String AUTOPLAY = "--autoplay";
    static final String CAPTURE = "--capture=";
    static final String CAPTURE_FRAME = "--capture-frame=";
    static final long DEFAULT_CAPTURE_FRAME = 120;

    public GameOptions {
        Objects.requireNonNull(seed, "seed");
        Objects.requireNonNull(tier, "tier");
        Objects.requireNonNull(capture, "capture");
        if (captureFrame < 1) {
            throw new IllegalArgumentException("--capture-frame counts from 1, not " + captureFrame);
        }
        if (!(speed >= 1 && speed <= 2)) {
            throw new IllegalArgumentException("--speed is between 1 and 2, not " + speed);
        }
        if (aiPace.isNegative()) {
            throw new IllegalArgumentException("--ai-pace takes milliseconds, not " + aiPace.toMillis());
        }
    }

    /// The options in `args`; for each, the last one wins.
    ///
    /// @throws IllegalArgumentException when a value does not parse
    public static GameOptions parse(String... args) {
        var spike = false;
        var seed = OptionalLong.empty();
        var tier = Tier.LOOKAHEAD;
        var pace = DEFAULT_AI_PACE;
        var autoplay = false;
        var speed = 1.0;
        Optional<Path> capture = Optional.empty();
        var captureFrame = DEFAULT_CAPTURE_FRAME;
        for (var arg : args) {
            if (arg.equals(SPIKE)) {
                spike = true;
            } else if (arg.startsWith(SPEED)) {
                try {
                    speed = Double.parseDouble(arg.substring(SPEED.length()));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(SPEED + " takes a number: " + arg, e);
                }
            } else if (arg.equals(AUTOPLAY)) {
                autoplay = true;
            } else if (arg.startsWith(CAPTURE_FRAME)) {
                captureFrame = number(arg, CAPTURE_FRAME);
            } else if (arg.startsWith(CAPTURE)) {
                capture = Optional.of(Path.of(arg.substring(CAPTURE.length())));
            } else if (arg.startsWith(SEED)) {
                seed = OptionalLong.of(number(arg, SEED));
            } else if (arg.startsWith(AI_PACE)) {
                pace = Duration.ofMillis(number(arg, AI_PACE));
            } else if (arg.startsWith(AI)) {
                tier = Tier.parse(arg.substring(AI.length()));
            }
        }
        return new GameOptions(spike, seed, tier, pace, speed, autoplay, capture, captureFrame);
    }

    private static long number(String arg, String prefix) {
        try {
            return Long.parseLong(arg.substring(prefix.length()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(prefix + " takes a number: " + arg, e);
        }
    }
}
