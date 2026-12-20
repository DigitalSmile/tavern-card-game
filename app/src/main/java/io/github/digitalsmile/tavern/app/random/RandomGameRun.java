package io.github.digitalsmile.tavern.app.random;

import io.github.digitalsmile.tavern.profile.random.RandomFilters;
import io.github.digitalsmile.tavern.profile.random.Roll;
import io.github.digitalsmile.tavern.profile.random.Roller;
import io.github.digitalsmile.tavern.profile.record.Mode;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/// The matches of one Random game (game-flow 7.4 step 5, ADR 0101): the first plays the roll
/// the page showed, and each "again" rolls anew under the same filters against the Record as the last
/// booking left it. Should nothing pass the filters any more, the last roll plays again.
public final class RandomGameRun implements Supplier<Roll> {

    private final RandomGameStart start;
    private final Roller roller;
    private final RandomGameBooking booking;
    private final RandomGenerator random;
    private Roll last;
    private boolean begun;

    public RandomGameRun(RandomGameStart start, Roller roller, RandomGameBooking booking, RandomGenerator random) {
        this.start = Objects.requireNonNull(start, "start");
        this.roller = Objects.requireNonNull(roller, "roller");
        this.booking = Objects.requireNonNull(booking, "booking");
        this.random = Objects.requireNonNull(random, "random");
        this.last = start.roll();
    }

    /// The roll of the match being played: the last one handed out.
    public synchronized Roll current() {
        return last;
    }

    /// The Random game's filters.
    public RandomFilters filters() {
        return start.filters();
    }

    /// The Random game's Mode (ADR 0182).
    public Mode mode() {
        return start.mode();
    }

    /// The next match's roll.
    @Override
    public synchronized Roll get() {
        if (begun) {
            last = roller.roll(booking.record(), start.filters(), random, start.mode()).orElse(last);
        }
        begun = true;
        return last;
    }
}
