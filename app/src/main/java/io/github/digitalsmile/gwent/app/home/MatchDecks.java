package io.github.digitalsmile.gwent.app.home;

import io.github.digitalsmile.gwent.rules.deck.Deck;

import java.util.Objects;

/// The decks of a match started from the main menu (ADR 0076).
///
/// @param human        the player's deck
/// @param humanName    its name
/// @param opponent     the opponent's deck
/// @param opponentName its name
public record MatchDecks(Deck human, String humanName, Deck opponent, String opponentName) {

    public MatchDecks {
        Objects.requireNonNull(human, "human");
        Objects.requireNonNull(humanName, "humanName");
        Objects.requireNonNull(opponent, "opponent");
        Objects.requireNonNull(opponentName, "opponentName");
    }
}
