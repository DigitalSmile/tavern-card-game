package io.github.digitalsmile.tavern.roster.dossier;

import io.github.digitalsmile.tavern.rules.state.Outcome;

import java.util.Objects;

/// A finished match from one player's side ([MatchReader]): how it ended, and what it showed of them.
///
/// @param player            the player read: 0 or 1
/// @param result            how the match ended
/// @param roundWins         the player's round wins
/// @param opponentRoundWins the opponent's round wins
/// @param margin            the player's point leads summed over the rounds they won (game-flow 4.1's
///                          `M` before its cap)
/// @param observation       what the match showed about the player
public record MatchRead(int player, Outcome result, int roundWins, int opponentRoundWins, int margin,
                        Observation observation) {

    public MatchRead {
        if (player != 0 && player != 1) {
            throw new IllegalArgumentException("no player " + player);
        }
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(observation, "observation");
    }

    public boolean won() {
        return result.winner() == player;
    }

    public boolean drawn() {
        return result.winner() < 0;
    }
}
