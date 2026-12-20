package io.github.digitalsmile.tavern.app.match.view;

import java.util.Objects;

/// One side's part of the [Scoreboard].
///
/// @param roundWins rounds won so far
/// @param passed    whether the side has passed this round
/// @param deck      its deck
/// @param graveyard its graveyard
public record SideBoard(int roundWins, boolean passed, PileView deck, PileView graveyard) {

    public static final SideBoard EMPTY = new SideBoard(0, false, PileView.EMPTY, PileView.EMPTY);

    public SideBoard {
        Objects.requireNonNull(deck, "deck");
        Objects.requireNonNull(graveyard, "graveyard");
    }

    public SideBoard withPassed(boolean value) {
        return new SideBoard(roundWins, value, deck, graveyard);
    }

    public SideBoard withRoundWins(int value) {
        return new SideBoard(value, passed, deck, graveyard);
    }

    public SideBoard withPiles(PileView deckValue, PileView graveyardValue) {
        return new SideBoard(roundWins, passed, deckValue, graveyardValue);
    }
}
