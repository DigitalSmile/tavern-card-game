package io.github.digitalsmile.tavern.ai.match;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.ai.fixture.AgentMatch;
import io.github.digitalsmile.tavern.ai.match.HeadlessMatch.Options;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.replay.ReplayRunner;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeadlessMatchTest {

    private final Engine engine = new Engine();

    private static MatchSetup setup(long seed) {
        return new MatchSetup(RuleSet.STANDARD, seed, TestCards.standardDeck0(), TestCards.standardDeck1());
    }

    @Test
    void aMatchPlaysToItsEndAndReplays() {
        var played = HeadlessMatch.play(engine, setup(5), new RandomAgent(1), new RandomAgent(2), Options.onState(1_000));
        assertTrue(played.over());
        assertEquals(played.state().result().orElseThrow().winner(), played.winner().orElseThrow());
        var replayed = new ReplayRunner(engine, TestCards.standardCatalog()).run(played.replay(), true);
        assertEquals(played.state().hash(), replayed.hash());
        assertEquals(played.actions(), played.replay().actions());
    }

    @Test
    void itPlaysTheMatchTheTestFixturePlays() {
        for (long seed = 1; seed <= 5; seed++) {
            var played = HeadlessMatch.play(engine, setup(seed), new RandomAgent(seed), new RandomAgent(~seed),
                    Options.onCopies(1_000));
            var fixture = AgentMatch.play(engine, seed, new RandomAgent(seed), new RandomAgent(~seed));
            assertEquals(fixture.hash(), played.state().hash(), "seed " + seed);
        }
    }

    @Test
    void theCapStopsAMatchUnfinished() {
        var played = HeadlessMatch.play(engine, setup(5), new RandomAgent(1), new RandomAgent(2), Options.onState(3));
        assertFalse(played.over());
        assertEquals(3, played.actions().size());
        assertTrue(played.winner().isEmpty());
        var none = HeadlessMatch.play(engine, setup(5), new RandomAgent(1), new RandomAgent(2), Options.onState(0));
        assertTrue(none.actions().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> Options.onState(-1));
    }

    @Test
    void theAgentsChooseOnTheStateItselfOrOnCopies() {
        Set<GameState> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        var random = new RandomAgent(3);
        Agent looking = (state, legal) -> {
            seen.add(state);
            return random.choose(state, legal);
        };
        var onState = HeadlessMatch.play(engine, setup(7), looking, looking, Options.onState(1_000));
        assertEquals(1, seen.size(), "the one state");
        assertSame(onState.state(), seen.iterator().next());
        seen.clear();
        var onCopies = HeadlessMatch.play(engine, setup(7), looking, looking, Options.onCopies(1_000));
        assertEquals(onCopies.actions().size(), seen.size(), "a new copy for every choice");
        assertFalse(seen.contains(onCopies.state()));
    }

    @Test
    void anAgentThatWatchesHearsEveryAction() {
        var heard = new ArrayList<Action>();
        var random = new RandomAgent(4);
        var watcher = new Agent() {
            @Override
            public Action choose(GameState state, List<Action> legalActions) {
                return random.choose(state, legalActions);
            }

            @Override
            public boolean watches() {
                return true;
            }

            @Override
            public void observed(GameState before, Action action, GameState after) {
                assertNotSame(before, after, "before is a copy");
                heard.add(action);
            }
        };
        var played = HeadlessMatch.play(engine, setup(9), watcher, new RandomAgent(5), Options.onState(1_000));
        assertEquals(played.actions(), heard);
    }

    @Test
    void whatAnAgentThrowsGoesToTheCaller() {
        Agent broken = (_, _) -> {
            throw new IllegalStateException("broken");
        };
        var failure = assertThrows(IllegalStateException.class,
                () -> HeadlessMatch.play(engine, setup(1), broken, broken, Options.onState(1_000)));
        assertEquals("broken", failure.getMessage());
    }
}
