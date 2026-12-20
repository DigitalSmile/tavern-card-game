package io.github.digitalsmile.tavern.host.match;

import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.rules.action.Action;

import java.util.Objects;

/// An action a Seat asks the host to apply (game-flow section 2): play, order, pass, mulligan swap,
/// choice. Its cards are named by the Seat's View aliases; the host checks and translates it, and
/// an illegal one is rejected, never applied.
public record Intent(Seat seat, Action action) {

    public Intent {
        Objects.requireNonNull(seat, "seat");
        Objects.requireNonNull(action, "action");
    }
}
