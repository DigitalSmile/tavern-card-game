package io.github.digitalsmile.tavern.app.match;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.IllegalActionException;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event.CardDrawn;
import io.github.digitalsmile.tavern.rules.event.Event.Conceded;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.replay.ReplayRunner;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class MatchSessionTest {

    @Test
    void aMatchStartsWithTheMulliganOfOneSide() {
        var session = MatchFixture.vanilla(1);
        assertEquals(Phase.MULLIGAN, session.snapshot().phase());
        assertTrue(session.humanToAct() ^ session.aiToAct());
        assertFalse(session.events().isEmpty(), "the coin flip and the deal");
        assertEquals(0, session.revision());
    }

    @Test
    void anIllegalActionChangesNothing() {
        var session = MatchFixture.vanilla(2);
        long hash = session.hash();
        assertThrows(IllegalActionException.class, () -> session.play(new EndTurn()));
        assertEquals(hash, session.hash());
        assertEquals(0, session.revision());
    }

    @Test
    void theAiTurnIsWorkedOutOnACopy() {
        var fresh = MatchFixture.vanilla(4);
        while (!fresh.aiToAct()) {
            fresh.play(fresh.legalActions().getLast());
        }
        long hash = fresh.hash();
        var turn = fresh.aiTurn();
        var action = turn.search().get();
        assertEquals(hash, fresh.hash(), "the search leaves the live state alone");
        assertEquals(fresh.revision(), turn.revision());
        assertTrue(fresh.legalActions().isEmpty(), "nothing for the human while the AI is to act");
        fresh.answer(turn.revision(), action);
        assertNotEquals(turn.revision(), fresh.revision());
        assertEquals(List.of(), fresh.answer(turn.revision(), action), "a stale answer does nothing");
    }

    @Test
    void onlyAnAgentsSeatHasAnAiTurn() {
        var session = MatchFixture.vanilla(3);
        while (!session.humanToAct()) {
            var turn = session.aiTurn();
            session.answer(turn.revision(), turn.search().get());
        }
        assertThrows(IllegalStateException.class, session::aiTurn);
    }

    @Test
    void aWholeMatchReplaysToTheSameState() {
        var session = MatchFixture.vanilla(5);
        MatchFixture.advance(session, _ -> false, 5);
        assertTrue(session.isOver());
        assertTrue(session.snapshot().result().isPresent());
        var replayed = new ReplayRunner(new Engine(), TestCards.standardCatalog()).run(session.replay());
        assertEquals(session.hash(), replayed.hash());
    }

    /// A random agent that ponders until it is stopped, counting the times.
    private static final class Ponderer implements Agent {

        private final RandomAgent agent = new RandomAgent(3);
        final AtomicInteger stopped = new AtomicInteger();

        @Override
        public Action choose(GameState state, List<Action> legal) {
            return agent.choose(state, legal);
        }

        @Override
        public boolean watches() {
            return true;
        }

        @Override
        public void ponder(GameState state, int me, BooleanSupplier stop) {
            while (!stop.getAsBoolean()) {
                Thread.onSpinWait();
            }
            stopped.incrementAndGet();
        }
    }

    @Test
    void theCharacterPondersWhileTheHumanThinksAndStopsWhenTheyAct() {
        // given
        var ponderer = new Ponderer();
        var setup = new MatchSetup(RuleSet.STANDARD, 6, TestCards.standardDeck0(), TestCards.standardDeck1());
        var session = new MatchSession(new Engine(), setup, ponderer, Optional.empty(), 1);
        while (!session.humanToAct()) {
            var turn = session.aiTurn();
            session.answer(turn.revision(), turn.search().get());
        }
        // then: it thinks while the human is to act
        assertTrue(session.pondering());
        // and stops before the human's action is applied
        session.play(session.legalActions().getFirst());
        assertTrue(ponderer.stopped.get() >= 1);
        assertTrue(session.humanToAct() == session.pondering(), "again only while the human is to act");
        if (session.pondering()) {
            session.concede();
        }
        assertFalse(session.pondering());
    }

    @Test
    void handingOffThePromptKeepsTheMatchAndStopsPondering() {
        var ponderer = new Ponderer();
        var setup = new MatchSetup(RuleSet.STANDARD, 6, TestCards.standardDeck0(), TestCards.standardDeck1());
        var session = new MatchSession(new Engine(), setup, ponderer, Optional.empty(), 1);
        try {
            while (!session.humanToAct()) {
                var turn = session.aiTurn();
                session.answer(turn.revision(), turn.search().get());
            }
            session.play(session.legalActions().getFirst());
            long revision = session.revision();
            long hash = session.hash();
            var replay = session.replay();
            var staleAction = session.legalActions().getLast();
            int stopped = ponderer.stopped.get();

            assertTrue(session.canAutoplay());
            assertTrue(session.enableAutoplay());
            assertFalse(session.enableAutoplay(), "the Seat is already playing itself");
            assertFalse(session.pondering());
            assertEquals(stopped + 1, ponderer.stopped.get());
            assertFalse(session.humanToAct());
            assertTrue(session.legalActions().isEmpty());
            assertThrows(IllegalActionException.class, () -> session.play(staleAction));
            assertEquals(revision, session.revision());
            assertEquals(hash, session.hash());
            assertEquals(replay, session.replay());

            var turn = session.aiTurn();
            session.answer(turn.revision(), turn.search().get());
            assertEquals(revision + 1, session.revision());
            assertEquals(replay.actions(), session.replay().actions().subList(0, replay.actions().size()));
        } finally {
            session.stopPondering();
        }
    }

    @Test
    void aStandInPlaysTheHumansSeat() {
        var engine = new Engine();
        var setup = new MatchSetup(RuleSet.STANDARD, 6, TestCards.standardDeck0(), TestCards.standardDeck1());
        var session = new MatchSession(engine, setup, new RandomAgent(1), Optional.of(new RandomAgent(2)));
        assertFalse(session.humanToAct());
        assertTrue(session.aiToAct());
        for (int i = 0; i < 1000 && !session.isOver(); i++) {
            var turn = session.aiTurn();
            session.answer(turn.revision(), turn.search().get());
        }
        assertThrows(IllegalActionException.class, () -> session.play(new EndTurn()), "nobody to click for");
        assertTrue(session.isOver(), "agents finish the match");
    }

    @Test
    void theHumanSeesOnlyTheirSeatsView() {
        var session = MatchFixture.starter(8);
        for (int step = 0; step < 40 && !session.isOver(); step++) {
            var state = session.snapshot();
            for (int alias : state.cards(MatchSession.AI, Zone.HAND)) {
                assertFalse(state.knows(alias), "the AI's hand is hidden");
            }
            for (int alias : state.cards(MatchSession.HUMAN, Zone.HAND)) {
                assertTrue(state.knows(alias));
            }
            assertEquals(0, state.cards(MatchSession.AI, Zone.DECK).length, "a deck is a count");
            if (session.humanToAct()) {
                session.play(session.legalActions().getFirst());
            } else {
                var turn = session.aiTurn();
                session.answer(turn.revision(), turn.search().get());
            }
        }
        assertTrue(session.events().stream().noneMatch(event -> event instanceof CardDrawn(int player, int _, int card)
                && player == MatchSession.AI && card != View.HIDDEN), "the AI's draws are hidden");
    }

    @Test
    void theHumanConcedesEvenOnTheAisTurnAndTheReplayKeepsIt() {
        var session = MatchFixture.vanilla(9);
        while (!session.aiToAct()) {
            session.play(session.legalActions().getLast());
        }
        var turn = session.aiTurn();
        var events = session.concede();
        assertEquals(new Conceded(MatchSession.HUMAN), events.get(events.size() - 2));
        assertTrue(session.isOver());
        assertTrue(session.snapshot().isOver());
        assertEquals(List.of(), session.answer(turn.revision(), turn.search().get()), "the AI's answer comes too late");
        assertThrows(IllegalStateException.class, session::concede);
        var replayed = new ReplayRunner(new Engine(), TestCards.standardCatalog()).run(session.replay());
        assertEquals(session.hash(), replayed.hash());
    }

    @Test
    void theStarterMatchUsesTheFrozenDecks() {
        var config = MatchConfig.tier1(7).withOpponent(Opponent.of(Tier.RANDOM));
        var session = MatchSession.starter(CardData.standard(), config);
        var state = session.snapshot();
        assertEquals(10, state.zoneSize(MatchSession.HUMAN, Zone.HAND));
        assertEquals(10, state.zoneSize(MatchSession.AI, Zone.HAND));
        assertTrue(state.leaderInstance(MatchSession.HUMAN) >= 0);
    }

    @Test
    void aMatchOfTwoChosenDecksDealsThem() {
        var data = CardData.standard();
        var human = StarterDecks.NILFGAARD.deck(data.pool());
        var opponent = StarterDecks.NORTHERN_REALMS.deck(data.pool());
        var session = MatchSession.of(data, human, opponent, MatchConfig.tier1(5));
        var state = session.snapshot();
        assertEquals(human.leader(), state.def(state.leaderInstance(MatchSession.HUMAN)));
        assertEquals(opponent.leader(), state.def(state.leaderInstance(MatchSession.AI)));
        assertEquals(5, session.replay().seed());
        assertEquals(DeckList.of(human), session.replay().deck0());
        assertEquals(DeckList.of(opponent), session.replay().deck1());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aCharacterPlaysItsDeckAgainstAStandInToTheEnd(boolean autoplayFromStart) {
        var data = CardData.standard();
        var liam = Roster.standard().find("liam-de-coronata").orElseThrow();
        var human = StarterDecks.NORTHERN_REALMS.deck(data.pool());
        var session = MatchSession.of(data, human, liam.deck().deck(data.pool()),
                MatchConfig.tier1(11).withOpponent(Opponent.of(liam)).withAutoplay(autoplayFromStart));
        if (!autoplayFromStart) {
            assertTrue(MatchFixture.advance(session, legal -> legal.stream().anyMatch(Action.PlayCard.class::isInstance),
                    11), "the player starts the match");
            assertTrue(session.enableAutoplay());
        }
        for (int i = 0; i < 1000 && !session.isOver(); i++) {
            var turn = session.aiTurn();
            session.answer(turn.revision(), turn.search().get());
        }
        assertTrue(session.isOver(), "Liam and his stand-in finish the match");
        assertEquals(DeckList.of(liam.deck().deck(data.pool())), session.replay().deck1());
    }
}
