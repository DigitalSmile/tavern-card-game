package io.github.digitalsmile.tavern.ai.policy;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PassPolicyTest {

    private final PassPolicy policy = PassPolicy.DEFAULT;

    /// Player 0 to act with `own` and player 1 with `enemy` board power; both hold `cards` cards.
    private static Given board(int own, int enemy, int cards) {
        var given = Given.state().melee(0, unit(1, own)).melee(1, unit(2, enemy));
        for (int i = 0; i < cards; i++) {
            given.hand(0, unit(10 + i, 3)).hand(1, unit(20 + i, 3));
        }
        return given;
    }

    private boolean passes(GameState state, int projected) {
        return policy.shouldPass(state, 0, OptionalInt.of(projected));
    }

    @Test
    void nothingToPlayMeansPass() {
        assertTrue(policy.shouldPass(board(5, 5, 3).build(), 0, OptionalInt.empty()));
    }

    @Test
    void aheadOfAPassedOpponentPasses() {
        assertTrue(passes(board(10, 5, 3).passed(1).build(), 12));
    }

    @Test
    void opponentPassedAndThisTurnTakesTheLead() {
        assertFalse(passes(board(5, 10, 3).passed(1).build(), 2));
    }

    @Test
    void opponentPassedAndTheRoundDecidesTheMatch() {
        assertFalse(passes(board(5, 40, 3).passed(1).roundWins(0, 1).round(2, 0).build(), -30));
    }

    @Test
    void opponentPassedFarAheadInRoundOneIsConceded() {
        assertTrue(passes(board(5, 40, 3).passed(1).build(), -30));
    }

    @Test
    void opponentPassedSlightlyAheadIsChased() {
        assertFalse(passes(board(5, 15, 3).passed(1).build(), -4));
        // but not with the last card
        assertTrue(passes(board(5, 15, 1).passed(1).build(), -4));
    }

    @Test
    void anOpponentWithoutCardsCannotAnswer() {
        assertTrue(passes(board(6, 5, 0).hand(0, unit(30, 3)).build(), 9));
    }

    @Test
    void aSafeLeadIsBankedInRoundOne() {
        assertTrue(passes(board(30, 10, 3).build(), 28));
        assertFalse(passes(board(15, 10, 3).build(), 13));
    }

    @Test
    void neverPassWhenLosingTheRoundLosesTheMatch() {
        assertFalse(passes(board(40, 10, 3).roundWins(0, 1).round(2, 0).build(), 38));
        assertFalse(passes(board(40, 10, 3).roundWins(1, 1).round(3, 0).build(), 38));
    }

    @Test
    void upARoundAndFarBehindSavesCards() {
        assertTrue(passes(board(5, 40, 3).roundWins(1, 0).round(2, 1).build(), -25));
        assertFalse(passes(board(5, 20, 3).roundWins(1, 0).round(2, 1).build(), -8));
    }

    @Test
    void thresholdsAreChecked() {
        assertThrows(IllegalArgumentException.class, () -> new PassPolicy(0, 20, 8));
        assertThrows(IllegalArgumentException.class, () -> new PassPolicy(15, -1, 8));
    }
}
