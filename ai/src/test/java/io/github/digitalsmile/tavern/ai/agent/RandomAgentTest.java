package io.github.digitalsmile.tavern.ai.agent;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RandomAgentTest {

    private final Engine engine = new Engine();

    private GameState newMatch() {
        return engine.newMatch(new MatchSetup(RuleSet.STANDARD, 3, TestCards.standardDeck0(), TestCards.standardDeck1()))
                .state();
    }

    private static final List<Action> TURN = List.of(
            new PlayCard(1, Row.MELEE, 0), new PlayCard(1, Row.RANGED, 0), new Pass());

    @Test
    void alwaysPicksALegalAction() {
        var state = newMatch();
        var agent = new RandomAgent(1);
        while (!state.isOver()) {
            var legal = engine.legalActions(state);
            var action = agent.choose(state, legal);
            assertTrue(legal.contains(action));
            engine.apply(state, action);
        }
    }

    @Test
    void sameSeedSameChoices() {
        var a = new RandomAgent(9);
        var b = new RandomAgent(9);
        var state = newMatch();
        for (int i = 0; i < 50; i++) {
            assertEquals(a.choose(state, TURN), b.choose(state, TURN));
        }
    }

    @Test
    void pickChoosesAsChooseWithoutAState() {
        var withState = new RandomAgent(4);
        var without = new RandomAgent(4);
        var state = newMatch();
        for (int i = 0; i < 50; i++) {
            assertEquals(withState.choose(state, TURN), without.pick(TURN));
        }
        assertThrows(IllegalArgumentException.class, () -> without.pick(List.of()));
    }

    @Test
    void stopChanceControlsPassing() {
        var state = newMatch();
        var never = new RandomAgent(1, 0.0);
        var always = new RandomAgent(1, 1.0);
        var seen = new ArrayList<Action>();
        for (int i = 0; i < 100; i++) {
            seen.add(never.choose(state, TURN));
            assertInstanceOf(Pass.class, always.choose(state, TURN));
        }
        assertTrue(seen.stream().noneMatch(action -> action instanceof Pass));
        assertTrue(seen.containsAll(TURN.subList(0, 2)));
        assertInstanceOf(Pass.class, never.choose(state, List.of(new Pass())));
    }

    @Test
    void rejectsBadArguments() {
        assertThrows(IllegalArgumentException.class, () -> new RandomAgent(1, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new RandomAgent(1).choose(newMatch(), List.of()));
    }
}
