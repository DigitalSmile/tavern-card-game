package io.github.digitalsmile.tavern.profile.random;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;

import java.util.Objects;

/// What a Random game rolled (game-flow 7.4): the opponent, and the player's Predefined deck, which
/// the player may adjust.
///
/// @param opponent the Character
/// @param deck     the player's deck
public record Roll(CharacterProfile opponent, PredefinedDeck deck) {

    public Roll {
        Objects.requireNonNull(opponent, "opponent");
        Objects.requireNonNull(deck, "deck");
    }

    /// This roll with the player's deck changed to `value`.
    public Roll withDeck(PredefinedDeck value) {
        return new Roll(opponent, value);
    }
}
