package io.github.digitalsmile.tavern.ai.eval;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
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
    void answersCountTheRemovalInHand() {
        // given: a removal card (id 0) and a plain one (id 1) in player 0's hand
        var removal = unit(61, 3);
        var state = Given.state().hand(0, removal, unit(62, 3)).hand(1, unit(63, 1), unit(64, 1)).build();
        var classes = CardClasses.of(Map.of(61, Set.of(CardClass.REMOVAL)));
        var keeps = new Evaluator(new Weights(8, 60, 0.5, 3, 1, 0.5, 1, 1, 0, 3), classes, RoundPlan.EVEN);
        var spends = new Evaluator(new Weights(8, 60, 0.5, 3, 1, 0.5, 1, 1, 0, -2), classes, RoundPlan.EVEN);
        // then
        assertEquals(3, keeps.evaluate(state, state, 0), 1e-9);
        assertEquals(-2, spends.evaluate(state, state, 0), 1e-9);
        assertEquals(0, new Evaluator(new Weights(8, 60, 0.5, 3, 1, 0.5, 1, 1, 0, 3)).evaluate(state, state, 0), 1e-9,
                "without classes nothing is removal");
        assertThrows(IllegalArgumentException.class, () -> new Weights(8, 60, 0.5, 3, 1, 0.5, 1, 1, 0, -9));
    }

    @Test
    void aPlanWeighsTheRoundItsLineStartsIn() {
        // given: round 1 ends with player 0 winning it a card up
        var root = Given.state().hand(0, unit(1, 1)).build();
        var leaf = Given.state().hand(0, unit(1, 1)).round(2, 1).roundWins(1, 0).build();
        var allIn = new RoundPlan(new double[]{1.5, 1, 1}, new double[]{0.5, 1, 1});
        // then
        assertEquals(60 + 8, evaluator.evaluate(root, leaf, 0), 1e-9);
        assertEquals(90 + 4, new Evaluator(WEIGHTS, CardClasses.NONE, allIn).evaluate(root, leaf, 0), 1e-9);
        assertEquals(1.5, allIn.roundWin(1));
        assertEquals(1, allIn.cards(5), "later rounds as the third");
        assertThrows(IllegalArgumentException.class, () -> new RoundPlan(new double[]{1, 1}, new double[]{1, 1, 1}));
        assertEquals(RoundPlan.EVEN, new RoundPlan(new double[]{1, 1, 1}, new double[]{1, 1, 1}));
    }

    @Test
    void weightsMustNotBeNegative() {
        assertThrows(IllegalArgumentException.class, () -> new Weights(-1, 60, 0.5, 3, 1, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new Weights(8, 60, 0.5, 3, 1, 0.5, 1, 1, -1));
        assertEquals(new Weights(8, 60, 0.5, 3, 1, 0.5, 1, 1, 0), Weights.DEFAULT);
        assertEquals(Weights.DEFAULT, new Evaluator().weights());
    }
}
