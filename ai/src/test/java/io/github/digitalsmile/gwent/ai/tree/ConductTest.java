package io.github.digitalsmile.gwent.ai.tree;

import io.github.digitalsmile.gwent.ai.belief.Belief;
import io.github.digitalsmile.gwent.ai.eval.Evaluator;
import io.github.digitalsmile.gwent.ai.habit.Prior;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.ai.policy.PassPolicy;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.fixture.TestScripts;
import io.github.digitalsmile.gwent.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// The search's conducts (ADR 0105) on hand-made root statistics.
class ConductTest {

    private static TreeSearch search(Conduct conduct) {
        return new TreeSearch(TestScripts.engine(), new Evaluator(), PassPolicy.DEFAULT, ActionFilter.NONE, Prior.NONE,
                new Budget(10, 0, 0), 0, Belief.EXACT, conduct);
    }

    /// A node of `visits` visits at `mean`, whose worst line was `worst` and `won` of them won the round.
    private static Node node(int visits, double mean, double worst, int won) {
        var node = new Node(0.5);
        for (int i = 0; i < visits; i++) {
            node.add(i == 0 ? worst : mean + (mean - worst) / (visits - 1), i < won);
        }
        return node;
    }

    private static TreeSearch.Visit visit(Object action, Node node) {
        return new TreeSearch.Visit(action instanceof Pass pass ? pass : new PlayCard((Integer) action, Row.MELEE, 0),
                node.visits, node.mean());
    }

    @Test
    void aNodeKeepsItsWorstLineAndItsRoundsWon() {
        var node = node(4, 0.6, 0.1, 3);
        assertEquals(0.1, node.worst, 1e-9);
        assertEquals(0.75, node.roundRate(), 1e-9);
        assertEquals(0.6, node.mean(), 1e-9);
    }

    @Test
    void theWorstCaseTakesTheSaferOfTwoLinesAboutEqual() {
        var bold = node(50, 0.600, 0.10, 0);
        var safe = node(40, 0.595, 0.45, 0);
        var visits = List.of(visit(0, bold), visit(1, safe));
        var nodes = List.of(bold, safe);
        assertEquals(0, search(Conduct.PLAIN).pick(visits, nodes, 0), "the most visited");
        assertEquals(1, search(new Conduct(2, 0, 0)).pick(visits, nodes, 0), "within 2 points, the safer");
        var far = node(40, 0.40, 0.45, 0);
        assertEquals(0, search(new Conduct(2, 0, 0)).pick(List.of(visit(0, bold), visit(1, far)), List.of(bold, far), 0),
                "too far below the best");
    }

    @Test
    void aSafePassIsTakenOnceTheRoundLooksWon() {
        var play = node(60, 0.7, 0.5, 30);
        var pass = node(20, 0.6, 0.5, 18);
        var visits = List.of(visit(0, play), visit(new Pass(), pass));
        var nodes = List.of(play, pass);
        assertEquals(0, search(Conduct.PLAIN).pick(visits, nodes, 0));
        assertEquals(1, search(new Conduct(0, 0.8, 0)).pick(visits, nodes, 0), "90 % of the passes won the round");
        assertEquals(0, search(new Conduct(0, 0.95, 0)).pick(visits, nodes, 0));
    }

    @Test
    void pointsUndoTheSquashing() {
        for (double points : new double[]{-80, -5, 0, 2, 45}) {
            assertEquals(points, TreeSearch.points(0.5 + 0.5 * Math.tanh(points / TreeSearch.SCALE)), 1e-6);
        }
    }

    @Test
    void conductsCombineAndStayInRange() {
        assertEquals(new Conduct(2, 0.8, 0.25), new Conduct(2, 0, 0).and(new Conduct(0, 0.8, 0)).and(new Conduct(0, 0, 0.25)));
        assertThrows(IllegalArgumentException.class, () -> new Conduct(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Conduct(0, 1.5, 0));
        assertThrows(IllegalArgumentException.class, () -> new Conduct(0, 0, 2));
    }
}
