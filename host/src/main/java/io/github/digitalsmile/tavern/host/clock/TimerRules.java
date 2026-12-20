package io.github.digitalsmile.tavern.host.clock;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// How long a player may think (game-flow 7.5, ADR 0198): the turn timer and the mulligan timer. A
/// multiplayer rule, not an engine one: the engine knows no time, and what a timeout plays is an
/// ordinary action in the replay. Single-player has [#NONE].
///
/// @param turn     a player's time for one turn, its choices and orders included; empty for none
/// @param mulligan a player's time for their whole mulligan; empty for none
public record TimerRules(Optional<Duration> turn, Optional<Duration> mulligan) {

    /// No timers.
    public static final TimerRules NONE = new TimerRules(Optional.empty(), Optional.empty());
    /// The turn timers a multiplayer game offers besides none.
    public static final List<Duration> TURN_CHOICES = List.of(Duration.ofSeconds(60), Duration.ofSeconds(90));
    /// The multiplayer mulligan timer.
    public static final Duration MULLIGAN = Duration.ofSeconds(45);

    public TimerRules {
        Objects.requireNonNull(turn, "turn");
        Objects.requireNonNull(mulligan, "mulligan");
        turn.ifPresent(TimerRules::positive);
        mulligan.ifPresent(TimerRules::positive);
    }

    /// A multiplayer game's timers: `turn` (none, 60 s or 90 s) and the 45 s mulligan.
    public static TimerRules multiplayer(Optional<Duration> turn) {
        return new TimerRules(turn, Optional.of(MULLIGAN));
    }

    private static void positive(Duration duration) {
        if (duration.isNegative() || duration.isZero()) {
            throw new IllegalArgumentException("a timer of " + duration);
        }
    }
}
