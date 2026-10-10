package io.github.digitalsmile.gwent.ai.agent;

import io.github.digitalsmile.gwent.ai.belief.Belief;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.ai.eval.RoundPlan;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.ai.tree.Conduct;
import io.github.digitalsmile.gwent.ai.tree.Recall;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Mulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Outcome;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Supplier;
import java.util.Set;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchAgentTest {

    private static final SearchAgent.Settings SMALL = SearchAgent.Settings.DEFAULT.withBudget(new Budget(150, 0, 0.5));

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
        for (int seed = 0; seed < 5; seed++) {
            var first = play(seed, new SearchAgent(engine, seed, SMALL), new RandomAgent(seed));
            var second = play(seed, new RandomAgent(seed), new SearchAgent(engine, seed, SMALL));
            wins += first.result().orElseThrow() == Outcome.PLAYER_0_WINS ? 1 : 0;
            wins += second.result().orElseThrow() == Outcome.PLAYER_1_WINS ? 1 : 0;
        }
        assertTrue(wins >= 9, "the search won only " + wins + " of 10");
    }

    @Test
    void sameSeedSamePlay() {
        var a = play(4, new SearchAgent(engine, 1, SMALL), new SearchAgent(engine, 2, SMALL));
        var b = play(4, new SearchAgent(engine, 1, SMALL), new SearchAgent(engine, 2, SMALL));
        assertEquals(a.hash(), b.hash());
    }

    @Test
    void aClockKeepsTheMatchWithinTheRules() {
        var capped = SMALL.withBudget(SMALL.budget().capped(Duration.ofMillis(5)));
        var state = play(3, new SearchAgent(engine, 1, capped, System::nanoTime), new RandomAgent(2));
        assertTrue(state.isOver());
    }

    @Test
    void mulligansByTheMulliganRules() {
        // given: a provision-4 card among strong ones, and a deck of provision-8 cards
        var weak = TestCards.unit(1, 2, Faction.NILFGAARD, CardColor.BRONZE, 4);
        var strong = TestCards.unit(2, 9, Faction.NILFGAARD, CardColor.GOLD, 11);
        var deckCard = TestCards.unit(3, 5, Faction.NILFGAARD, CardColor.BRONZE, 8);
        var state = Given.state().mulliganOf(0, 3).hand(0, weak, strong).deck(0, deckCard, deckCard).build();
        var agent = new SearchAgent(engine, 1, SMALL);
        // then
        assertEquals(new Mulligan(0), agent.choose(state, engine.legalActions(state)));
        state.blacklistForMulligan(0, 1);
        state.moveCard(0, 0, Zone.DECK, 0);
        state.moveCard(2, 0, Zone.HAND);
        assertEquals(new EndMulligan(), agent.choose(state, engine.legalActions(state)));
    }

    @Test
    void aFilterThatLeavesOnlyThePassPasses() {
        var state = Given.state().melee(0, unit(1, 3)).hand(0, unit(2, 5)).melee(1, unit(3, 6)).passed(1).build();
        var settings = new SearchAgent.Settings(SMALL.weights(), SMALL.pass(), SMALL.mulligan(),
                (position, me, legal) -> List.of(new Pass()), SMALL.prior(), SMALL.budget(), 0, Belief.EXACT, CardClasses.NONE, RoundPlan.EVEN, Conduct.PLAIN,
                Recall.NONE);
        assertInstanceOf(Pass.class, new SearchAgent(engine, 1, settings).choose(state, engine.legalActions(state)));
    }

    @Test
    void everyGoldLostTiltsTheRisk() {
        // given: two golds of player 0's in its graveyard, a bronze too
        var gold = TestCards.unit(5, 9, Faction.NORTHERN_REALMS, CardColor.GOLD, 10);
        var state = Given.state().graveyard(0, gold, gold, unit(6, 2)).hand(0, unit(1, 3)).build();
        var tilted = new SearchAgent(engine, 1, SMALL.withConduct(new Conduct(0, 0, 0.25)));
        // then
        assertEquals(0.5, tilted.risk(state, 0), 1e-9);
        assertEquals(0, new SearchAgent(engine, 1, SMALL).risk(state, 0), "no tilt");
    }

    @Test
    void everyRoundLostRaisesAGamblersRisk() {
        var state = Given.state().hand(0, unit(1, 3)).roundWins(0, 1).round(2, 0).build();
        var gambler = new SearchAgent(engine, 1, SMALL.withConduct(Conduct.PLAIN.withGamble(0.3)));
        assertEquals(0.3, gambler.risk(state, 0), 1e-9);
        assertEquals(0, gambler.risk(state, 1), 1e-9, "player 1 lost no round");
    }

    @Test
    void twoCardsWithoutAConsumeMakeAnAgentHungry() {
        // given: hungry agents, one holding plain units, one only cards that consume
        var eater = new CardDef(77, Faction.MONSTERS, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, 2, 0, 4,
                List.of(), Set.of("consume"), 77, false, true);
        var plain = Given.state().hand(0, unit(1, 3), unit(2, 4), unit(6, 2)).hand(1, unit(3, 1), unit(4, 1), unit(5, 1))
                .build();
        var eating = Given.state().hand(0, eater, eater, eater).hand(1, unit(3, 1), unit(4, 1), unit(5, 1)).build();
        var playing = new SearchAgent.Settings(SMALL.weights(), SMALL.pass(), SMALL.mulligan(),
                (position, me, legal) -> legal.stream().filter(action -> !(action instanceof Pass)).toList(),
                SMALL.prior(), SMALL.budget(), 0, Belief.EXACT, CardClasses.NONE, RoundPlan.EVEN,
                Conduct.PLAIN.withHunger(0.4), Recall.NONE);
        var hungry = new SearchAgent(engine, 1, playing);
        var fed = new SearchAgent(engine, 1, playing);
        assertEquals(0, hungry.risk(plain, 0), 1e-9);
        // when: each plays two cards, the other player one between
        for (int turn = 0; turn < 2; turn++) {
            play(plain, hungry);
            play(eating, fed);
        }
        // then
        assertEquals(0.4, hungry.risk(plain, 0), 1e-9, "two plain units");
        assertEquals(0, fed.risk(eating, 0), 1e-9, "each card consumed");
    }

    /// Lets `agent` play one of player 0's hand cards, then player 1 its first hand card.
    private void play(GameState state, SearchAgent agent) {
        var legal = engine.legalActions(state).stream().filter(action -> action instanceof PlayCard).toList();
        engine.apply(state, agent.choose(state.copy(), legal));
        while (state.activePlayer() == 0 && !state.isOver()) {
            engine.apply(state, engine.legalActions(state).getFirst());
        }
        engine.apply(state, engine.legalActions(state).stream().filter(action -> action instanceof PlayCard)
                .findFirst().orElseThrow());
        while (state.activePlayer() == 1 && !state.isOver()) {
            engine.apply(state, engine.legalActions(state).getFirst());
        }
    }

    @Test
    void aRecallingAgentFollowsTheMatchAndStillPlaysTheSameMatchFromASeed() {
        var keeping = SMALL.withRecall(Recall.TREE);
        assertTrue(new SearchAgent(engine, 1, keeping).watches());
        assertFalse(new SearchAgent(engine, 1, SMALL).watches(), "a batch's agent starts afresh");
        var a = playWatched(4, new SearchAgent(engine, 1, keeping), new SearchAgent(engine, 2, SMALL));
        var b = playWatched(4, new SearchAgent(engine, 1, keeping), new SearchAgent(engine, 2, SMALL));
        assertEquals(a.hash(), b.hash());
    }

    @Test
    void onlyAPonderingAgentThinksAhead() {
        var state = Given.state().hand(0, unit(1, 3), unit(2, 5)).hand(1, unit(3, 4), unit(4, 2)).turnOf(1).build();
        var looks = new int[1];
        new SearchAgent(engine, 1, SMALL.withRecall(Recall.TREE)).ponder(state, 0, () -> looks[0]++ > 10);
        assertEquals(0, looks[0], "keeping the tree is not pondering");
        new SearchAgent(engine, 1, SMALL.withRecall(Recall.PONDER)).ponder(state, 0, () -> looks[0]++ > 10);
        assertEquals(12, looks[0]);
    }

    /// Like [#play], telling every watching agent each action.
    private GameState playWatched(long seed, Agent agent0, Agent agent1) {
        var state = engine.newMatch(new MatchSetup(RuleSet.STANDARD, seed, TestCards.standardDeck0(),
                TestCards.standardDeck1())).state();
        var agents = new Agent[]{agent0, agent1};
        while (!state.isOver()) {
            var legal = engine.legalActions(state);
            var action = agents[state.activePlayer()].choose(state.copy(), legal);
            var before = state.copy();
            engine.apply(state, action);
            for (var agent : agents) {
                if (agent.watches()) {
                    agent.observed(before, action, state);
                }
            }
        }
        return state;
    }

    @Test
    void aSlipIsARandomActionItsRulesAllow() {
        // given: a hand of three; the filter bars the 9 (id 2)
        var state = Given.state().hand(0, unit(1, 3), unit(2, 5), unit(3, 9)).hand(1, unit(4, 1)).build();
        ActionFilter no9 = (position, me, legal) -> legal.stream()
                .filter(action -> !(action instanceof PlayCard(int id, var _, int _) && id == 2)).toList();
        var settings = SMALL.withBudget(SMALL.budget().withSlip(1));
        var slipping = new SearchAgent.Settings(settings.weights(), settings.pass(), settings.mulligan(), no9,
                settings.prior(), settings.budget(), 0, Belief.EXACT, CardClasses.NONE, RoundPlan.EVEN, Conduct.PLAIN,
                Recall.NONE);
        var agent = new SearchAgent(engine, 3, slipping);
        var legal = engine.legalActions(state);
        var seen = new HashSet<Action>();
        for (int i = 0; i < 60; i++) {
            seen.add(agent.choose(state, legal));
        }
        // then: every action the rule allows but the pass (ADR 0171), and never the barred one
        var plays = new HashSet<>(no9.apply(state, 0, legal));
        plays.remove(new Pass());
        assertEquals(plays, seen);
    }

    @Test
    void whenToPassIsAlwaysTheSearchs() {
        // given: three plays and a pass
        var plays = List.<Action>of(new PlayCard(1, Row.MELEE, 0), new PlayCard(2, Row.MELEE, 0),
                new PlayCard(3, Row.RANGED, 0));
        var allowed = new ArrayList<Action>(plays);
        allowed.add(new Pass());
        var rng = Pcg32.seeded(5);
        Supplier<Action> worst = () -> plays.getLast();
        for (int i = 0; i < 40; i++) {
            // then: the search's pass stands, whether the decision slips or blunders (ADR 0171)
            assertEquals(new Pass(), SearchAgent.weaken(new Pass(), allowed, true, false, rng, worst));
            assertEquals(new Pass(), SearchAgent.weaken(new Pass(), allowed, false, true, rng, worst));
            // and a slip plays a random action, never the pass; a blunder the worst; else the search's
            assertTrue(plays.contains(SearchAgent.weaken(plays.getFirst(), allowed, true, false, rng, worst)));
            assertEquals(plays.getLast(), SearchAgent.weaken(plays.getFirst(), allowed, false, true, rng, worst));
            assertEquals(plays.getFirst(), SearchAgent.weaken(plays.getFirst(), allowed, false, false, rng, worst));
        }
        assertEquals(new Pass(), SearchAgent.weaken(new Pass(), List.of(new Pass()), true, false, rng, worst));
    }

    @Test
    void aWeakAgentNeverGivesARoundAwayWhileItsSearchPlaysOn() {
        // given: early in a round, nothing played, the opponent with a hand of its own
        var early = Given.state().hand(0, unit(1, 3), unit(2, 5), unit(3, 9)).hand(1, unit(4, 1), unit(5, 2)).build();
        var legal = engine.legalActions(early);
        var slipping = SMALL.withBudget(SMALL.budget().withSlip(1));
        var blundering = SMALL.withBudget(SMALL.budget().withBlunder(1));
        for (long seed = 1; seed <= 20; seed++) {
            assertFalse(new SearchAgent(engine, seed, SMALL).choose(early, legal) instanceof Pass, "the search plays on");
            // then: neither the slipping nor the blundering agent passes
            assertFalse(new SearchAgent(engine, seed, slipping).choose(early, legal) instanceof Pass);
            assertFalse(new SearchAgent(engine, seed, blundering).choose(early, legal) instanceof Pass);
        }
    }

    @Test
    void aBlunderTakesTheActionTheSearchValuesLeast() {
        // given: a 1, a 5 and a 9 (id 2) in hand against a 6 on the board, the opponent passed
        var state = Given.state().hand(0, unit(1, 1), unit(2, 5), unit(3, 9)).melee(1, unit(4, 6)).passed(1)
                .build();
        var legal = engine.legalActions(state);
        var blundering = SMALL.withBudget(SMALL.budget().withBlunder(1));
        for (long seed = 1; seed <= 4; seed++) {
            // then: the careful search wins with the 9, a blunder never plays it
            assertTrue(new SearchAgent(engine, seed, SMALL).choose(state, legal) instanceof PlayCard(int id, var _, int _)
                    && id == 2);
            assertFalse(new SearchAgent(engine, seed, blundering).choose(state, legal) instanceof PlayCard(int id, var _,
                    int _) && id == 2);
        }
    }

    @Test
    void needsALegalAction() {
        var state = Given.state().hand(0, unit(1, 3)).build();
        assertThrows(IllegalArgumentException.class, () -> new SearchAgent(engine, 1).choose(state, List.of()));
        assertEquals(new Pass(), new SearchAgent(engine, 1).choose(state, List.of(new Pass())));
    }
}
