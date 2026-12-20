package io.github.digitalsmile.tavern.ai.fixture;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.invariant.InvariantChecker;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;

import static org.junit.jupiter.api.Assertions.assertTrue;

/// Whole matches between two [Agent]s, played headless on the engine.
public final class AgentMatch {

    private AgentMatch() {
    }

    /// Plays a vanilla match of the standard test decks with match seed `seed`, `agent0` as player 0 and
    /// `agent1` as player 1, and returns the final state. An agent chooses on a copy of the state; every
    /// action must be legal and leave the invariants holding, and every agent that watches hears it.
    public static GameState play(Engine engine, long seed, Agent agent0, Agent agent1) {
        var state = engine.newMatch(new MatchSetup(RuleSet.STANDARD, seed, TestCards.standardDeck0(),
                TestCards.standardDeck1())).state();
        var agents = new Agent[]{agent0, agent1};
        boolean watched = agent0.watches() || agent1.watches();
        while (!state.isOver()) {
            var legal = engine.legalActions(state);
            var action = agents[state.activePlayer()].choose(state.copy(), legal);
            assertTrue(legal.contains(action), action::toString);
            var before = watched ? state.copy() : null;
            engine.apply(state, action);
            InvariantChecker.requireValid(state);
            for (var agent : agents) {
                if (agent.watches()) {
                    agent.observed(before, action, state);
                }
            }
        }
        return state;
    }
}
