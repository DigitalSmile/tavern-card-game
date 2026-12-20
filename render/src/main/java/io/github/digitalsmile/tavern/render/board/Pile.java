package io.github.digitalsmile.tavern.render.board;

/// The stacks beside the board (design system 2.2): each side's deck right of its hand, face down,
/// and its graveyard left of it, face up. Cards drawn come from a deck, cards destroyed fly to a
/// graveyard (ADR 0044).
public enum Pile {
    PLAYER_DECK,
    PLAYER_GRAVEYARD,
    OPPONENT_DECK,
    OPPONENT_GRAVEYARD;

    public boolean isDeck() {
        return this == PLAYER_DECK || this == OPPONENT_DECK;
    }

    public boolean isPlayers() {
        return this == PLAYER_DECK || this == PLAYER_GRAVEYARD;
    }
}
