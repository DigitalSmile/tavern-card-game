package io.github.digitalsmile.tavern.ai.tree;

import io.github.digitalsmile.tavern.ai.tree.TreeSearch.Visit;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// How a search takes its answer from the root's statistics (ADR 0105); the conducts are in
/// [ConductTest].
class RootChoiceTest {

    private final RootChoice plain = new RootChoice(Conduct.PLAIN);

    /// A node of `visits` visits alternating between `mean - half` and `mean + half`.
    private static Node node(int visits, double mean, double half) {
        var node = new Node(0.5);
        for (int i = 0; i < visits; i++) {
            node.add(i % 2 == 0 ? mean - half : mean + half, false);
        }
        return node;
    }

    private static Visit visit(int id, Node node) {
        return new Visit(new PlayCard(id, Row.MELEE, 0), node.visits, node.mean());
    }

    @Test
    void riskTakesTheLineThatVariesOrTheOneThatDoesNot() {
        // given: a steady line most visited, a varied one a little below it, and a wild one too rarely tried
        var steady = node(50, 0.60, 0.01);
        var varied = node(30, 0.58, 0.20);
        var rare = node(20, 0.59, 0.40);
        var visits = List.of(visit(0, steady), visit(1, varied), visit(2, rare));
        var nodes = List.of(steady, varied, rare);
        // then
        assertEquals(0, plain.pick(visits, nodes, new Risk(0)), "the most visited");
        assertEquals(1, plain.pick(visits, nodes, new Risk(1)), "the varied line within half of the most visits");
        assertEquals(0, plain.pick(visits, nodes, new Risk(-1)), "the steady line");
    }

    @Test
    void theResultListsTheRootMostVisitedFirst() {
        // given: a root whose second action was visited more
        var state = Given.state().hand(0, unit(1, 2), unit(2, 7)).hand(1, unit(9, 1)).build();
        Action first = new PlayCard(0, Row.MELEE, 0);
        Action second = new Pass();
        var real = new LinkedHashMap<ActionKey, Action>();
        real.put(ActionKey.of(state, 0, first), first);
        real.put(ActionKey.of(state, 0, second), second);
        var root = new Node(0.5);
        root.children.put(ActionKey.of(state, 0, first), node(10, 0.4, 0));
        root.children.put(ActionKey.of(state, 0, second), node(30, 0.6, 0));
        // when
        var result = plain.result(root, real, List.of(first, second), 40, new Risk(0));
        // then
        assertEquals(second, result.action());
        assertEquals(40, result.iterations());
        assertEquals(List.of(second, first), result.root().stream().map(Visit::action).toList());
        // and a root without a visited child takes the first legal action
        var empty = plain.result(new Node(0.5), real, List.of(first, second), 0, new Risk(0));
        assertEquals(first, empty.action());
        assertEquals(List.of(), empty.root());
    }
}
