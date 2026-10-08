package io.github.digitalsmile.gwent.ai.tree;

import io.github.digitalsmile.gwent.ai.eval.Evaluator;
import io.github.digitalsmile.gwent.ai.habit.Prior;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.ai.policy.PassPolicy;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestScripts;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.state.GameState;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A tree kept between decisions (ADR 0106).
class RecallTest {

    private final Engine engine = TestScripts.engine();
    private final TreeSearch search = new TreeSearch(engine, new Evaluator(), PassPolicy.DEFAULT, ActionFilter.NONE,
            Prior.NONE, new Budget(100, 0, 0), 0);

    private static GameState state() {
        return Given.state().hand(0, unit(1, 2), unit(2, 7), unit(3, 4)).hand(1, unit(9, 1), unit(10, 6))
                .deck(0, unit(4, 3), unit(4, 3)).deck(1, unit(11, 3), unit(11, 3)).build();
    }

    @Test
    void aKeptTreeGrowsDecisionByDecision() {
        var state = state();
        var tree = search.tree(state);
        search.search(state, 0, Pcg32.seeded(1), null, 0, tree);
        assertEquals(100, tree.visits());
        search.search(state, 0, Pcg32.seeded(2), null, 0, tree);
        assertEquals(200, tree.visits(), "the second search starts from the first one's tree");
    }

    @Test
    void theRootStepsDownWhatWasPlayed() {
        var state = state();
        var tree = search.tree(state);
        var action = search.search(state, 0, Pcg32.seeded(1), null, 0, tree).action();
        var after = state.copy();
        engine.apply(after, action);
        // then
        assertTrue(search.advance(tree, state, action, after));
        assertTrue(search.follows(tree, after));
        assertTrue(tree.visits() > 0, "what the search saw below the action");
        assertFalse(search.advance(tree, state, action, after), "the tree stands for the position after");
        assertThrows(IllegalArgumentException.class, () -> search.search(state, 0, Pcg32.seeded(1), null, 0, tree));
    }

    @Test
    void ponderingGrowsTheTreeWhileTheOpponentIsToAct() {
        // given: player 0 played its 7, player 1 is to act
        var state = state();
        engine.apply(state, engine.legalActions(state).stream()
                .filter(action -> action.toString().contains("instanceId=1")).findFirst().orElseThrow());
        assertEquals(1, state.activePlayer());
        var tree = search.tree(state);
        // when: pondering until stopped after 50 iterations
        var looks = new AtomicInteger();
        int run = search.ponder(state, 0, Pcg32.seeded(1), () -> looks.incrementAndGet() > 50, tree, 10_000);
        // then
        assertEquals(50, run);
        assertEquals(50, tree.visits());
        assertEquals(30, search.ponder(state, 0, Pcg32.seeded(2), () -> false, tree, 80), "up to its cap");
        // and the opponent's reply leads to what was pondered
        var reply = engine.legalActions(state).getFirst();
        var after = state.copy();
        engine.apply(after, reply);
        assertTrue(search.advance(tree, state, reply, after));
    }
}
