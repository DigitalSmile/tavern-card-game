package io.github.digitalsmile.gwent.net.lobby.series;

import java.util.Objects;
import java.util.Optional;

/// A Match of the Series as everyone sees it (ADR 0200).
///
/// @param deckA   the deck the first entrant played
/// @param deckB   the second entrant's
/// @param winner  the entrant who won it, 0 or 1; empty for a draw
/// @param forfeit whether the loser forfeited it: a no-show, or away past the grace
public record PlayedMatch(String deckA, String deckB, Optional<Integer> winner, boolean forfeit) {

    public PlayedMatch {
        Objects.requireNonNull(deckA, "deckA");
        Objects.requireNonNull(deckB, "deckB");
        Objects.requireNonNull(winner, "winner");
    }
}
