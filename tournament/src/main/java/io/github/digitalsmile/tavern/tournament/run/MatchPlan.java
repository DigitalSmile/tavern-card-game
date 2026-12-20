package io.github.digitalsmile.tavern.tournament.run;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;

import java.util.Objects;
import java.util.Optional;

/// The player's next Match in a Run (ADR 0168): its seed, the player's deck in the first Seat, the Character
/// across on the deck it chose, and the Match so far when a saved Run goes on inside it.
///
/// @param seed         the Match's seed
/// @param playerDeck   the player's deck
/// @param opponentDeck the Character's
/// @param opponent     the Character, on its deck
/// @param resume       the saved Match so far, if any
public record MatchPlan(long seed, PredefinedDeck playerDeck, PredefinedDeck opponentDeck, CharacterProfile opponent,
                        Optional<MatchInProgress> resume) {

    public MatchPlan {
        Objects.requireNonNull(playerDeck, "playerDeck");
        Objects.requireNonNull(opponentDeck, "opponentDeck");
        Objects.requireNonNull(opponent, "opponent");
        Objects.requireNonNull(resume, "resume");
    }
}
