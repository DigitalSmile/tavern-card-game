package io.github.digitalsmile.tavern.ai.character;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.ai.agent.LookaheadAgent;
import io.github.digitalsmile.tavern.ai.agent.SearchAgent;
import io.github.digitalsmile.tavern.ai.character.rule.NeverDryPass;
import io.github.digitalsmile.tavern.ai.character.rule.NoGoldIn;
import io.github.digitalsmile.tavern.ai.fixture.AgentMatch;
import io.github.digitalsmile.tavern.ai.fixture.Personas;
import io.github.digitalsmile.tavern.ai.habit.CardTest;
import io.github.digitalsmile.tavern.ai.habit.Habit;
import io.github.digitalsmile.tavern.ai.habit.Lean;
import io.github.digitalsmile.tavern.ai.habit.Move;
import io.github.digitalsmile.tavern.ai.habit.Prior;
import io.github.digitalsmile.tavern.ai.policy.PassPolicy;
import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersonaTest {

    private final Engine engine = new Engine();

    @Test
    void aBudgetSeatsTheSearch() {
        var prior = Prior.of(List.of(new Habit("anything", List.of(new Lean(Move.PLAY, CardTest.ANY, 0.2)))));
        var budget = new Budget(120, 1, 0.8);
        var persona = Personas.of(new Values(1.4, 1, 1, 1, 1, 0.5), Set.of(Mask.CARDS), List.of(new NeverDryPass()),
                prior, budget);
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
        assertEquals(new Budget(10, 0, 0), persona.withBudget(new Budget(10, 0, 0)).budget());
    }

    @Test
    void aCharacterPlaysWholeMatchesWithinItsRules() {
        var persona = Personas.of(Values.NEUTRAL, Set.of(), List.of(new NoGoldIn(1), new NeverDryPass()));
        var rules = persona.search(SearchAgent.Settings.DEFAULT).filter();
        for (long seed = 0; seed < 3; seed++) {
            var agent = persona.agent(engine, seed);
            Agent audited = (state, legal) -> {
                var action = agent.choose(state, legal);
                assertTrue(rules.apply(state, state.activePlayer(), legal).contains(action), action::toString);
                return action;
            };
            assertTrue(AgentMatch.play(engine, seed, audited, new LookaheadAgent(engine, seed)).isOver());
        }
    }
}
