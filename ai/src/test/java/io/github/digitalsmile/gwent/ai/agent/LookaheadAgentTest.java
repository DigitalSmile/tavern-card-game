package io.github.digitalsmile.gwent.ai.agent;

import io.github.digitalsmile.gwent.ai.eval.Weights;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.ai.policy.MulliganPolicy;
import io.github.digitalsmile.gwent.ai.policy.PassPolicy;
import io.github.digitalsmile.gwent.ai.search.TurnSearch;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Mulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.fixture.TestScripts;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Outcome;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LookaheadAgentTest {

    private static final LookaheadAgent.Settings PER_DECISION = new LookaheadAgent.Settings(
            LookaheadAgent.Settings.DEFAULT.weights(), LookaheadAgent.Settings.DEFAULT.pass(),
            LookaheadAgent.Settings.DEFAULT.mulligan(), LookaheadAgent.Settings.DEFAULT.budget(), false);

    private final Engine engine = new Engine();

    /// Plays a vanilla match between two agents and returns the final state.
    private GameState play(long seed, Agent agent0, Agent agent1) {
        var state = engine.newMatch(new MatchSetup(RuleSet.STANDARD, seed, TestCards.standardDeck0(),
                TestCards.standardDeck1())).state();
        var agents = new Agent[]{agent0, agent1};
        while (!state.isOver()) {
            var legal = engine.legalActions(state);
            var action = agents[state.activePlayer()].choose(state.copy(), legal);
            assertTrue(legal.contains(action), action::toString);
            engine.apply(state, action);
            InvariantChecker.requireValid(state);
        }
        return state;
    }

    @Test
    void beatsTheRandomAgentFromEitherSeat() {
        int wins = 0;
        for (int seed = 0; seed < 10; seed++) {
            var first = play(seed, new LookaheadAgent(engine, seed), new RandomAgent(seed));
            var second = play(seed, new RandomAgent(seed), new LookaheadAgent(engine, seed));
            wins += first.result().orElseThrow() == Outcome.PLAYER_0_WINS ? 1 : 0;
            wins += second.result().orElseThrow() == Outcome.PLAYER_1_WINS ? 1 : 0;
        }
        assertTrue(wins >= 17, "tier 1 won only " + wins + " of 20");
    }

    @Test
    void sameSeedSamePlay() {
        var a = play(4, new LookaheadAgent(engine, 1), new LookaheadAgent(engine, 2));
        var b = play(4, new LookaheadAgent(engine, 1), new LookaheadAgent(engine, 2));
        assertEquals(a.hash(), b.hash());
    }

    @Test
    void samplingPerDecisionStillBeatsTheRandomAgentAndReproduces() {
        int wins = 0;
        for (int seed = 0; seed < 10; seed++) {
            var first = play(seed, new LookaheadAgent(engine, seed, PER_DECISION), new RandomAgent(seed));
            var second = play(seed, new RandomAgent(seed), new LookaheadAgent(engine, seed, PER_DECISION));
            wins += first.result().orElseThrow() == Outcome.PLAYER_0_WINS ? 1 : 0;
            wins += second.result().orElseThrow() == Outcome.PLAYER_1_WINS ? 1 : 0;
        }
        assertTrue(wins >= 17, "tier 1 won only " + wins + " of 20");
        var a = play(4, new LookaheadAgent(engine, 1, PER_DECISION), new LookaheadAgent(engine, 2));
        var b = play(4, new LookaheadAgent(engine, 1, PER_DECISION), new LookaheadAgent(engine, 2));
        assertEquals(a.hash(), b.hash());
    }

    @Test
    void theTurnPlanIsTheDefault() {
        assertTrue(LookaheadAgent.Settings.DEFAULT.turnPlan());
    }

    @Test
    void mulligansTheWeakestCardThenStops() {
        // given: a provision-4 card among strong ones, and a deck of provision-8 cards
        var weak = TestCards.unit(1, 2, Faction.NILFGAARD, CardColor.BRONZE, 4);
        var strong = TestCards.unit(2, 9, Faction.NILFGAARD, CardColor.GOLD, 11);
        var deckCard = TestCards.unit(3, 5, Faction.NILFGAARD, CardColor.BRONZE, 8);
        var state = Given.state().mulliganOf(0, 3).hand(0, weak, strong).deck(0, deckCard, deckCard).build();
        var agent = new LookaheadAgent(engine, 1);
        // then
        assertEquals(new Mulligan(0), agent.choose(state, engine.legalActions(state)));
        state.blacklistForMulligan(0, 1);
        state.moveCard(0, 0, Zone.DECK, 0);
        state.moveCard(2, 0, Zone.HAND);
        assertEquals(new EndMulligan(), agent.choose(state, engine.legalActions(state)));
    }

    @Test
    void passesAheadOfAPassedOpponent() {
        var state = Given.state().melee(0, unit(1, 9)).hand(0, unit(2, 5)).melee(1, unit(3, 4)).passed(1).build();
        assertInstanceOf(Pass.class, new LookaheadAgent(engine, 1).choose(state, engine.legalActions(state)));
    }

    @Test
    void playsOnBehindAPassedOpponentWhenItCanTakeTheLead() {
        var state = Given.state().melee(0, unit(1, 3)).hand(0, unit(2, 5)).melee(1, unit(3, 6)).passed(1).build();
        var action = new LookaheadAgent(engine, 1).choose(state, engine.legalActions(state));
        assertEquals(1, ((PlayCard) action).instanceId());
    }

    @Test
    void aFilterThatLeavesOnlyThePassPasses() {
        var state = Given.state().melee(0, unit(1, 3)).hand(0, unit(2, 5)).melee(1, unit(3, 6)).passed(1).build();
        var settings = new LookaheadAgent.Settings(Weights.DEFAULT, PassPolicy.DEFAULT, MulliganPolicy.DEFAULT,
                TurnSearch.DEFAULT_BUDGET, true, (position, me, legal) -> List.of(new Pass()));
        assertInstanceOf(Pass.class, new LookaheadAgent(engine, 1, settings).choose(state, engine.legalActions(state)));
    }

    @Test
    void aFilterWithoutThePassKeepsPlayingAndKeepsToIt() {
        // given: ahead of a passed opponent, which passes without a filter; the 9 (id 1) is barred
        var state = Given.state().hand(0, unit(1, 2), unit(2, 9)).melee(0, unit(3, 9)).melee(1, unit(4, 4))
                .passed(1).build();
        ActionFilter noPassNo9 = (position, me, legal) -> legal.stream()
                .filter(action -> !(action instanceof Pass) && !(action instanceof PlayCard(int id, var _, int _)
                        && id == 1)).toList();
        var settings = new LookaheadAgent.Settings(Weights.DEFAULT, PassPolicy.DEFAULT, MulliganPolicy.DEFAULT,
                TurnSearch.DEFAULT_BUDGET, true, noPassNo9);
        // when
        var action = new LookaheadAgent(engine, 1, settings).choose(state, engine.legalActions(state));
        // then
        assertEquals(0, ((PlayCard) action).instanceId());
    }

    @Test
    void answersAChoiceWithTheSearch() {
        // given: Thunder played, its target pending: the enemy 5 (id 2) or the own 5 (id 1)
        var scripted = TestScripts.engine();
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(1, 5))
                .melee(1, unit(2, 5)).hand(1, unit(9, 1)).build();
        scripted.apply(state, new PlaySpecial(0));
        // then
        assertEquals(new Choose(List.of(2)),
                new LookaheadAgent(scripted, 1).choose(state, scripted.legalActions(state)));
    }

    @Test
    void doesNotPeekAtHiddenCards() {
        // given: the same position twice, but player 1 holds different cards
        var a = Given.state().hand(0, unit(1, 3), unit(2, 6)).hand(1, unit(3, 9)).deck(1, unit(4, 1)).build();
        var b = a.copy();
        b.moveCard(2, 1, Zone.DECK);
        b.moveCard(3, 1, Zone.HAND);
        // then: same seed, same decision
        assertEquals(new LookaheadAgent(engine, 7).choose(a, engine.legalActions(a)),
                new LookaheadAgent(engine, 7).choose(b, engine.legalActions(b)));
    }

    @Test
    void needsALegalAction() {
        var state = Given.state().hand(0, unit(1, 3)).build();
        assertThrows(IllegalArgumentException.class, () -> new LookaheadAgent(engine, 1).choose(state, List.of()));
        assertEquals(new Pass(), new LookaheadAgent(engine, 1).choose(state, List.of(new Pass())));
    }
}
