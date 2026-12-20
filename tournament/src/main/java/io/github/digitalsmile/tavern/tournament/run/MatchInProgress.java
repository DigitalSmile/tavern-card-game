package io.github.digitalsmile.tavern.tournament.run;

import io.github.digitalsmile.tavern.rules.replay.Replay;

import java.util.Objects;

/// The player's Match being played in a Run, as saved inside it (game-flow 7.3: "Load resumes at the Run hub
/// or inside the Match", ADR 0168): the two decks and the replay so far, the player in the first Seat.
///
/// @param playerDeck   the id of the player's deck
/// @param opponentDeck the id of the Character's
/// @param replay       the Match so far
public record MatchInProgress(String playerDeck, String opponentDeck, Replay replay) {

    public MatchInProgress {
        Objects.requireNonNull(playerDeck, "playerDeck");
        Objects.requireNonNull(opponentDeck, "opponentDeck");
        Objects.requireNonNull(replay, "replay");
    }
}
