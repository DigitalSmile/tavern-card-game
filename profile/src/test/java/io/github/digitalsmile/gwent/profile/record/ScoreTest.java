package io.github.digitalsmile.gwent.profile.record;

import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.roster.dossier.MatchRead;
import io.github.digitalsmile.gwent.roster.dossier.Observation;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.state.Outcome;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// Game-flow 4.1's formula: `round(100 × T × R × D × F) + M`.
class ScoreTest {

    static MatchRead read(Outcome result, int roundWins, int opponentRoundWins, int margin) {
        return new MatchRead(0, result, roundWins, opponentRoundWins, margin, new Observation(new DeckList(1, 2,
                List.of()), Map.of(), OptionalInt.empty(), 0, Map.of(), Map.of(), List.of()));
    }

    @Test
    void scenarioOneATierThreeWinTwoToOne() {
        var score = new Score(StrengthTier.T3, Result.WIN_2_1, Difficulty.NORMAL, false, 12);
        assertEquals(225 + 12, score.points());
    }

    @Test
    void theFactorsMultiplyAndTheMarginIsCapped() {
        assertEquals(125 + 50, new Score(StrengthTier.T1, Result.WIN_2_0, Difficulty.NORMAL, false, 80).points());
        assertEquals(Math.round(100 * 3.5 * 1.25 * 1.5 * 0.5) + 20,
                new Score(StrengthTier.T4, Result.WIN_2_0, Difficulty.HARD, true, 20).points());
        assertEquals(40 + 3, new Score(StrengthTier.T1, Result.DRAW, Difficulty.NORMAL, false, 3).points());
        assertEquals(Math.round(100 * 5.0 * 0.2 * 0.5), new Score(StrengthTier.T5, Result.LOSS_1_2, Difficulty.STORY,
                false, 9).points(), "no margin on a loss");
        assertEquals(0, new Score(StrengthTier.T2, Result.LOSS_0_2, Difficulty.NORMAL, false, 0).points());
        assertThrows(IllegalArgumentException.class,
                () -> new Score(StrengthTier.T2, Result.DRAW, Difficulty.NORMAL, false, -1));
    }

    @Test
    void theResultComesFromTheRounds() {
        assertEquals(Result.WIN_2_0, Result.of(read(Outcome.PLAYER_0_WINS, 2, 0, 9)));
        assertEquals(Result.WIN_2_1, Result.of(read(Outcome.PLAYER_0_WINS, 2, 1, 9)));
        assertEquals(Result.DRAW, Result.of(read(Outcome.DRAW, 1, 1, 0)));
        assertEquals(Result.LOSS_1_2, Result.of(read(Outcome.PLAYER_1_WINS, 1, 2, 4)));
        assertEquals(Result.LOSS_0_2, Result.of(read(Outcome.PLAYER_1_WINS, 0, 2, 0)));
    }

    @Test
    void theDifficultyScalesTheIterationsAndReadsFromItsWord() {
        assertEquals(0.25, Difficulty.STORY.iterations());
        assertEquals(1, Difficulty.NORMAL.iterations());
        assertEquals(4, Difficulty.HARD.iterations());
        for (var difficulty : Difficulty.values()) {
            assertEquals(difficulty, Difficulty.parse(difficulty.word()));
        }
        assertThrows(IllegalArgumentException.class, () -> Difficulty.parse("nightmare"));
    }
}
