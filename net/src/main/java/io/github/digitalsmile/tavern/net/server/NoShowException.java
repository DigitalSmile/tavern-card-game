package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.host.seat.Seat;

import java.io.Serial;
import java.util.Set;

/// Nobody came to any remote Seat of a match in time (game-flow 7.5, ADR 0198): the match is void.
public final class NoShowException extends Exception {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient Set<Seat> seats;

    public NoShowException(Set<Seat> seats) {
        super("nobody came to " + seats);
        this.seats = Set.copyOf(seats);
    }

    /// The empty Seats.
    public Set<Seat> seats() {
        return seats;
    }
}
