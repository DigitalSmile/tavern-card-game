package io.github.digitalsmile.gwent.ai.character;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.ai.agent.LookaheadAgent;
import io.github.digitalsmile.gwent.ai.agent.SearchAgent;
import io.github.digitalsmile.gwent.ai.character.rule.NeverDryPass;
import io.github.digitalsmile.gwent.ai.character.rule.NoGoldIn;
import io.github.digitalsmile.gwent.ai.belief.Belief;
import io.github.digitalsmile.gwent.ai.habit.CardTest;
import io.github.digitalsmile.gwent.ai.habit.Habit;
import io.github.digitalsmile.gwent.ai.habit.Lean;
import io.github.digitalsmile.gwent.ai.habit.Move;
import io.github.digitalsmile.gwent.ai.habit.Prior;
import io.github.digitalsmile.gwent.ai.policy.PassPolicy;
import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.GameState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersonaTest {

    private final Engine engine = new Engine();

    private GameState play(long seed, Agent agent0, Agent agent1) {
        var state = engine.newMatch(new MatchSetup(RuleSet.STANDARD, seed, TestCards.standardDeck0(),
                TestCards.standardDeck1())).state();
        var agents = new Agent[]{agent0, agent1};
        while (!state.isOver()) {
            var legal = engine.legalActions(state);
            var action = agents[state.activePlayer()].choose(state.copy(), legal);
            assertTrue(legal.contains(action), action::toString);
            engine.apply(state, action);
        }
        return state;
    }

    @Test
    void theNeutralPersonaIsTierOne() {
        assertEquals(LookaheadAgent.Settings.DEFAULT, Persona.NEUTRAL.settings(LookaheadAgent.Settings.DEFAULT));
        var persona = play(3, Persona.NEUTRAL.agent(engine, 1), new LookaheadAgent(engine, 2));
        var plain = play(3, new LookaheadAgent(engine, 1), new LookaheadAgent(engine, 2));
        assertEquals(plain.hash(), persona.hash());
    }

    @Test
    void aBudgetSeatsTheSearch() {
        var prior = Prior.of(List.of(new Habit("anything", List.of(new Lean(Move.PLAY, CardTest.ANY, 0.2)))));
        var budget = new Budget(120, 1, 0.8);
        var persona = new Persona(new Values(1.4, 1, 1, 1, 1, 0.5), Set.of(Mask.CARDS), List.of(new NeverDryPass()),
                prior, Optional.of(budget), Belief.EXACT);
        var settings = persona.search(SearchAgent.Settings.DEFAULT);
        assertEquals(0, settings.weights().card());
        assertEquals(1.4, settings.weights().tempo(), 1e-9);
        assertEquals(persona.values().pass(PassPolicy.DEFAULT), settings.pass());
        assertEquals(prior, settings.prior());
        assertEquals(budget, settings.budget());
        assertEquals(0.5, settings.risk());
        var state = Given.state().hand(0, unit(1, 3)).build();
        assertFalse(settings.filter().apply(state, 0, engine.legalActions(state)).contains(new Pass()));
        assertInstanceOf(SearchAgent.class, persona.agent(engine, 1));
        assertInstanceOf(LookaheadAgent.class, Persona.NEUTRAL.agent(engine, 1), "no Budget: tier 1");
        assertEquals(Optional.of(new Budget(10, 0, 0)), Persona.NEUTRAL.withBudget(new Budget(10, 0, 0)).budget());
    }

    @Test
    void aCharacterOnTheSearchPlaysWholeMatchesWithinItsRules() {
        var persona = new Persona(new Values(1, 1, 1, 1, 1, 0), Set.of(), List.of(new NeverDryPass()), Prior.NONE,
                Optional.of(new Budget(60, 2, 0.5)), Belief.EXACT);
        var rule = new NeverDryPass();
        Agent audited = (state, legal) -> {
            var action = persona.agent(engine, 5).choose(state, legal);
            assertTrue(rule.apply(state, state.activePlayer(), legal).contains(action), action::toString);
            return action;
        };
        assertTrue(play(6, audited, new LookaheadAgent(engine, 2)).isOver());
    }

    @Test
    void valuesMasksAndRulesMakeTheSettings() {
        var persona = new Persona(new Values(1.4, 1, 1, 1, 1, 0.5), Set.of(Mask.CARDS), List.of(new NeverDryPass()));
        var settings = persona.settings(LookaheadAgent.Settings.DEFAULT);
        assertEquals(0, settings.weights().card());
        assertEquals(1.4, settings.weights().tempo(), 1e-9);
        assertEquals(persona.values().pass(LookaheadAgent.Settings.DEFAULT.pass()), settings.pass());
        // and the rule holds: a fresh round, no card of his yet, no pass
        var state = Given.state().hand(0, unit(1, 3)).build();
        assertFalse(settings.filter().apply(state, 0, engine.legalActions(state)).contains(new Pass()));
    }

    @Test
    void aCharacterPlaysWholeMatchesWithinItsRules() {
        var persona = new Persona(Values.NEUTRAL, Set.of(), List.of(new NoGoldIn(1), new NeverDryPass()));
        var rules = persona.settings(LookaheadAgent.Settings.DEFAULT).filter();
        for (long seed = 0; seed < 3; seed++) {
            var agent = persona.agent(engine, seed);
            Agent audited = (state, legal) -> {
                var action = agent.choose(state, legal);
                assertTrue(rules.apply(state, state.activePlayer(), legal).contains(action), action::toString);
                return action;
            };
            assertTrue(play(seed, audited, new LookaheadAgent(engine, seed)).isOver());
        }
    }
}
