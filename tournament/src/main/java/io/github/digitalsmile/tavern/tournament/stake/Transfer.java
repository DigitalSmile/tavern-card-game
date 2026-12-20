package io.github.digitalsmile.tavern.tournament.stake;

import java.util.Objects;

/// One card moving between entrants of a Modern Run (ADR 0185): a Stake taken, a card paid into or out of a
/// Pot. Cards are never created or destroyed by it.
///
/// @param card the card id
/// @param from the entrant it leaves, or [#POT]
/// @param to   the entrant it joins, or [#POT]
public record Transfer(int card, String from, String to) {

    /// A Cup's Pot, as the side of a Transfer.
    public static final String POT = "pot";

    public Transfer {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.equals(to)) {
            throw new IllegalArgumentException("card " + card + " moves from " + from + " to itself");
        }
    }
}
