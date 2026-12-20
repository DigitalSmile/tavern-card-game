package io.github.digitalsmile.tavern.tournament.score;

import io.github.digitalsmile.tavern.profile.record.Difficulty;
import io.github.digitalsmile.tavern.profile.record.Result;
import io.github.digitalsmile.tavern.profile.record.Score;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.dossier.MatchRead;
import io.github.digitalsmile.tavern.roster.dossier.Observation;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The Score of a Match of a Series no Record books (game-flow 4.1).
class MatchScoringTest {

    private static final Observation SEEN = new Observation(new DeckList(202181, 202140, List.of(122101)), Map.of(),
            OptionalInt.empty(), 0, Map.of(), List.of());

    private static MatchRead read(Outcome outcome, int roundWins, int opponentRoundWins, int margin) {
        return new MatchRead(0, outcome, roundWins, opponentRoundWins, margin, SEEN);
    }

    @Test
    void aMatchCountsAtNormalAgainstTheOtherEntrantsTier() {
        var won = read(Outcome.PLAYER_0_WINS, 2, 1, 12);
        assertEquals(new Score(StrengthTier.T2, Result.WIN_2_1, Difficulty.NORMAL, false, 12),
                MatchScoring.score(won, StrengthTier.T2, false));
        // 100 × 1.5 × 1 + 12
        assertEquals(162, MatchScoring.points(won, StrengthTier.T2));
        // a declined Stake halves it: 100 × 1.5 × 0.5 + 12
        assertEquals(87, MatchScoring.score(won, StrengthTier.T2, true).points());
    }

    @Test
    void aLossEarnsNoMarginAndADrawItsShare() {
        assertEquals(0, MatchScoring.points(read(Outcome.PLAYER_1_WINS, 0, 2, 30), StrengthTier.T4));
        // 100 × 2.25 × 0.4 + 5
        assertEquals(95, MatchScoring.points(read(Outcome.DRAW, 1, 1, 5), StrengthTier.T3));
    }
}
