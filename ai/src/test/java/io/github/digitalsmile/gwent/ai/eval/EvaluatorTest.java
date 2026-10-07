package io.github.digitalsmile.gwent.ai.eval;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.state.Outcome;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EvaluatorTest {

    private static final Weights WEIGHTS = new Weights(8, 60, 0.5, 3, 1, 0.5);
    private final Evaluator evaluator = new Evaluator(WEIGHTS);

    @Test
    void scoreDifferenceAndCardAdvantage() {
        // given: player 0 has 5 + 3 on the board and a card in hand, player 1 has 4 on the board
        var state = Given.state().melee(0, unit(1, 5)).ranged(0, unit(2, 3)).hand(0, unit(4, 1))
                .melee(1, unit(3, 4)).build();
        // then
        assertEquals(8 + (8 - 4), evaluator.evaluate(state, state, 0));
        assertEquals(-12, evaluator.evaluate(state, state, 1));
    }

    @Test
    void engineValueCountsArmorShieldVitalityAndUnlockedCharges() {
        // given
        var state = Given.state().melee(0, unit(1, 5), unit(2, 3)).build();
        state.setArmor(0, 2);
        state.addStatus(0, Status.SHIELD);
        state.setVitality(1, 2);
        state.setCharges(1, 3);
        // then
        assertEquals(0.5 * 2 + 3 + 2 + 0.5 * 3, evaluator.engine(state, 0));
        // and Bleeding counts against, a Locked unit's charges don't count
        state.setVitality(1, -2);
        state.addStatus(1, Status.LOCK);
        assertEquals(0.5 * 2 + 3 - 2, evaluator.engine(state, 0));
    }

    @Test
    void cooldownOrdersCountAsOneChargeAndLeaderChargesCount() {
        var state = Given.state().melee(0, unit(1, 5)).build();
        state.setCharges(0, -1);
        state.setCharges(state.leaderInstance(0), 2);
        assertEquals(0.5 + 0.5 * 2, evaluator.engine(state, 0));
    }

    @Test
    void rowEffectsOnASideCountAgainstIt() {
        // given: Frost for 2 more turns on player 0's melee row with one unit, Storm on an empty row
        var state = Given.state().melee(0, unit(1, 5)).build();
        state.setRowEffect(0, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        state.setRowEffect(0, Row.RANGED, Optional.of(RowEffect.STORM), 2);
        // then
        assertEquals(-4, evaluator.engine(state, 0));
        assertEquals(0, evaluator.engine(state, 1));
    }

    @Test
    void aFinishedMatchIsWonLostOrDrawn() {
        var root = Given.state().melee(0, unit(1, 5)).build();
        var leaf = root.copy();
        leaf.setPhase(Phase.MATCH_OVER);
        leaf.setResult(Outcome.PLAYER_0_WINS);
        assertEquals(Evaluator.WIN, evaluator.evaluate(root, leaf, 0));
        assertEquals(-Evaluator.WIN, evaluator.evaluate(root, leaf, 1));
        leaf.setResult(Outcome.DRAW);
        assertEquals(0, evaluator.evaluate(root, leaf, 0));
    }

    @Test
    void aLineThatEndsTheRoundCountsTheRoundWinAndCards() {
        // given: player 0 had a card in hand at the root; the line won round 1
        var root = Given.state().hand(0, unit(1, 5)).melee(1, unit(2, 9)).build();
        var leaf = root.copy();
        leaf.setRound(2);
        leaf.setRoundWins(0, 1);
        // then: the new round's board doesn't count, the round win and card advantage do
        assertEquals(8 + 60, evaluator.evaluate(root, leaf, 0));
        assertEquals(-8 - 60, evaluator.evaluate(root, leaf, 1));
    }

    @Test
    void tempoScalesTheBoardAndHazardTheRowEffects() {
        var state = Given.state().melee(0, unit(1, 5)).melee(1, unit(2, 2)).build();
        state.setRowEffect(0, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        var weights = new Weights(8, 60, 0.5, 3, 1, 0.5, 2, 0, 0);
        assertEquals(2 * 3, new Evaluator(weights).evaluate(state, state, 0), "Frost's 4 is not counted");
        assertEquals(3 - 4, evaluator.evaluate(state, state, 0));
    }

    @Test
    void holdCountsTheOwnHandsProvisionsWhileALaterRoundCanUseThem() {
        // given: player 0 holds two 4-provision cards, player 1 one
        var given = Given.state().hand(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1));
        var holding = new Evaluator(new Weights(8, 60, 0.5, 3, 1, 0.5, 1, 1, 0.5));
        var first = given.build();
        assertEquals(8 + 0.5 * 8, holding.evaluate(first, first, 0));
        assertEquals(-8 + 0.5 * 4, holding.evaluate(first, first, 1), "the evaluating side holds only its own hand");
        // then: up a round it still holds; when losing the round loses the match, or in the last, not
        var up = given.round(2, 0).roundWins(1, 0).build();
        assertEquals(8 + 0.5 * 8, holding.evaluate(up, up, 0));
        var down = given.round(2, 0).roundWins(0, 1).build();
        assertEquals(8, holding.evaluate(down, down, 0));
        var last = given.round(3, 0).roundWins(1, 1).build();
        assertEquals(8, holding.evaluate(last, last, 0));
    }

    @Test
    void weightsMustNotBeNegative() {
        assertThrows(IllegalArgumentException.class, () -> new Weights(-1, 60, 0.5, 3, 1, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new Weights(8, 60, 0.5, 3, 1, 0.5, 1, 1, -1));
        assertEquals(new Weights(8, 60, 0.5, 3, 1, 0.5, 1, 1, 0), Weights.DEFAULT);
        assertEquals(Weights.DEFAULT, new Evaluator().weights());
    }
}
