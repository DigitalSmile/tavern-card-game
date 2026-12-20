package io.github.digitalsmile.tavern.net.lobby.series;

import io.github.digitalsmile.tavern.tournament.series.Side;

import java.util.Objects;
import java.util.Optional;

/// A Match of the Series as everyone sees it (ADR 0200).
///
/// @param deckA   the deck entrant A played
/// @param deckB   entrant B's
/// @param winner  the entrant who won it; empty for a draw
/// @param forfeit whether the loser forfeited it: a no-show, or away past the grace
public record PlayedMatch(String deckA, String deckB, Optional<Side> winner, boolean forfeit) {

    public PlayedMatch {
        Objects.requireNonNull(deckA, "deckA");
        Objects.requireNonNull(deckB, "deckB");
        Objects.requireNonNull(winner, "winner");
    }
}
