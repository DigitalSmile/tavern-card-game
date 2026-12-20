package io.github.digitalsmile.tavern.host.match;

import io.github.digitalsmile.tavern.host.seat.Seat;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/// A Character thinking ahead while a player is to act (game-flow 2.2, ADR 0106), over a copy of the
/// host's state taken after the View `sequence`: `think` runs the agent's pondering until its stop says
/// so. It may run on another thread; whoever starts it stops it before the player's answer is
/// submitted, or the host waits for it.
///
/// @param seat     the Character's Seat
/// @param sequence the View its state was taken after
/// @param think    the pondering, given when to stop
public record Pondering(Seat seat, int sequence, Consumer<BooleanSupplier> think) {

    public Pondering {
        Objects.requireNonNull(seat, "seat");
        Objects.requireNonNull(think, "think");
    }
}
