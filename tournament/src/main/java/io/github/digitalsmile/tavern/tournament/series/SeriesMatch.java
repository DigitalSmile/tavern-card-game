package io.github.digitalsmile.tavern.tournament.series;

import java.util.Objects;
import java.util.Optional;

/// One Match of a Series: the deck each entrant played and who won it.
///
/// @param deckA  the deck entrant A played
/// @param deckB  the deck entrant B played
/// @param winner the entrant who won; empty for a draw
public record SeriesMatch(String deckA, String deckB, Optional<Side> winner) {

    public SeriesMatch {
        Objects.requireNonNull(deckA, "deckA");
        Objects.requireNonNull(deckB, "deckB");
        Objects.requireNonNull(winner, "winner");
    }

    /// The deck `side` played.
    public String deck(Side side) {
        return side == Side.A ? deckA : deckB;
    }
}
