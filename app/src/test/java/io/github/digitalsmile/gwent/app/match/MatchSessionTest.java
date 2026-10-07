package io.github.digitalsmile.gwent.app.match;

import io.github.digitalsmile.gwent.ai.agent.RandomAgent;
import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.IllegalActionException;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.replay.ReplayRunner;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchSessionTest {

    @Test
    void aMatchStartsWithTheMulliganOfOneSide() {
        var session = MatchFixture.vanilla(1);
        assertEquals(Phase.MULLIGAN, session.state().phase());
        assertTrue(session.humanToAct() ^ session.aiToAct());
        assertFalse(session.events().isEmpty(), "the coin flip and the deal");
        assertEquals(0, session.revision());
    }

    @Test
    void anIllegalActionChangesNothing() {
        var session = MatchFixture.vanilla(2);
        long hash = session.state().hash();
        assertThrows(IllegalActionException.class, () -> session.play(new EndTurn()));
        assertEquals(hash, session.state().hash());
        assertEquals(0, session.revision());
    }

    @Test
    void theAiTurnIsWorkedOutOnACopy() {
        var fresh = MatchFixture.vanilla(4);
        while (!fresh.aiToAct()) {
            fresh.play(fresh.legalActions().getLast());
        }
        long hash = fresh.state().hash();
        var turn = fresh.aiTurn();
        var action = turn.search().get();
        assertEquals(hash, fresh.state().hash(), "the search leaves the live state alone");
        assertEquals(fresh.revision(), turn.revision());
        fresh.play(action);
        assertNotEquals(turn.revision(), fresh.revision());
    }

    @Test
    void onlyAnAgentsSeatHasAnAiTurn() {
        var session = MatchFixture.vanilla(3);
        while (!session.humanToAct()) {
            session.play(session.aiTurn().search().get());
        }
        assertThrows(IllegalStateException.class, session::aiTurn);
    }

    @Test
    void aWholeMatchReplaysToTheSameState() {
        var session = MatchFixture.vanilla(5);
        MatchFixture.advance(session, _ -> false, 5);
        assertTrue(session.isOver());
        assertTrue(session.state().result().isPresent());
        var replayed = new ReplayRunner(new Engine(), RuleSet.STANDARD, TestCards.standardCatalog()).run(session.replay());
        assertEquals(session.state().hash(), replayed.hash());
    }

    @Test
    void aStandInPlaysTheHumansSeat() {
        var engine = new Engine();
        var setup = new MatchSetup(RuleSet.STANDARD, 6, TestCards.standardDeck0(), TestCards.standardDeck1());
        var session = new MatchSession(engine, setup, new RandomAgent(1), Optional.of(new RandomAgent(2)));
        assertFalse(session.humanToAct());
        assertTrue(session.aiToAct());
        for (int i = 0; i < 1000 && !session.isOver(); i++) {
            session.play(session.aiTurn().search().get());
        }
        assertTrue(session.isOver(), "agents finish the match");
    }

    @Test
    void theStarterMatchUsesTheFrozenDecks() {
        var session = MatchSession.starter(CardData.standard(), MatchConfig.tier1(7).withTier(Tier.RANDOM));
        var state = session.state();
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
        assertEquals(human.leader(), session.state().leader(MatchSession.HUMAN));
        assertEquals(opponent.leader(), session.state().leader(MatchSession.AI));
        assertEquals(5, session.replay().seed());
        assertEquals(DeckList.of(human), session.replay().deck0());
        assertEquals(DeckList.of(opponent), session.replay().deck1());
    }
}
