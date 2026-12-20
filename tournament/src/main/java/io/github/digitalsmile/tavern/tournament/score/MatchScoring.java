package io.github.digitalsmile.tavern.tournament.score;

import io.github.digitalsmile.tavern.profile.record.Difficulty;
import io.github.digitalsmile.tavern.profile.record.Result;
import io.github.digitalsmile.tavern.profile.record.Score;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.dossier.MatchRead;

/// The Score of a Match of a Series that no Record books (game-flow 4.1, ADR 0167): a Character's, or a person's
/// against a Character in a lobby. It is played at Normal difficulty: `T` the other entrant's Tier (a person's
/// rating band), `R` the Match's result, `M` its margin, and `F` one half when an entrant declined the Stake.
public final class MatchScoring {

    private MatchScoring() {
    }

    /// The Score of the Match `read` describes, against an entrant of Tier `opponent`.
    public static Score score(MatchRead read, StrengthTier opponent, boolean declinedStake) {
        return new Score(opponent, Result.of(read), Difficulty.NORMAL, declinedStake, read.margin());
    }

    /// The points of [#score] without a declined Stake.
    public static int points(MatchRead read, StrengthTier opponent) {
        return score(read, opponent, false).points();
    }
}
