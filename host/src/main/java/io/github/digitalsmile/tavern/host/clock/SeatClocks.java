package io.github.digitalsmile.tavern.host.clock;

import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganStarted;
import io.github.digitalsmile.tavern.rules.event.Event.TurnStarted;
import io.github.digitalsmile.tavern.rules.state.Phase;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/// The players' running timers (ADR 0198). A Seat's clock starts at its first prompt of a turn or a
/// mulligan and runs over every prompt of it (orders, choices, ending the turn): it starts anew when
/// the Seat's turn or mulligan starts, and when the Seat is asked after the other one was (a choice in
/// the other player's turn). Times come from the caller, so the clocks are plain values to test.
/// Not thread-safe.
public final class SeatClocks {

    private final TimerRules rules;
    private final Map<Seat, Instant> deadlines = new EnumMap<>(Seat.class);
    private final Set<Seat> fresh = EnumSet.allOf(Seat.class);
    private Optional<Seat> lastAsked = Optional.empty();

    public SeatClocks(TimerRules rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    /// Follows a step's public events: a Seat's turn or mulligan starting resets its clock.
    public void observe(List<Event> events) {
        for (var event : events) {
            switch (event) {
                case TurnStarted(int player) -> fresh.add(Seat.of(player));
                case MulliganStarted(int player, int _) -> fresh.add(Seat.of(player));
                default -> {
                }
            }
        }
    }

    /// `seat` is asked at `now` in `phase`: when its time runs out, or empty without a timer.
    public Optional<Instant> asked(Seat seat, Phase phase, Instant now) {
        var limit = phase == Phase.MULLIGAN ? rules.mulligan() : rules.turn();
        boolean restart = fresh.remove(seat);
        restart |= !lastAsked.equals(Optional.of(seat));
        restart |= !deadlines.containsKey(seat);
        if (restart) {
            limit.ifPresentOrElse(duration -> deadlines.put(seat, now.plus(duration)), () -> deadlines.remove(seat));
        }
        lastAsked = Optional.of(seat);
        return Optional.ofNullable(deadlines.get(seat));
    }
}
