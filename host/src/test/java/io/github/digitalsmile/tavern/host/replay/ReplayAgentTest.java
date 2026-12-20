package io.github.digitalsmile.tavern.host.replay;

import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.host.match.MatchHost;
import io.github.digitalsmile.tavern.host.seat.CharacterOccupant;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A recorded Match played back by its two Seats (ADR 0179).
class ReplayAgentTest {

    private final Engine engine = new Engine();
    private final MatchSetup setup = new MatchSetup(RuleSet.STANDARD, 17, TestCards.standardDeck0(),
            TestCards.standardDeck1());

    @Test
    void aRecordedMatchPlaysBackToTheSameEnd() {
        // given: a Match of two random players, played to its end
        var played = MatchHost.builder(engine, setup)
                .seat(Seat.FIRST, new CharacterOccupant(new RandomAgent(1)))
                .seat(Seat.SECOND, new CharacterOccupant(new RandomAgent(2)))
                .start();
        played.run(10_000);
        assertTrue(played.over());
        var replay = played.replay();
        // when: both Seats play it back from its setup, each turn asked twice as a stale answer would be
        var first = ReplayAgent.of(replay);
        var watched = MatchHost.builder(engine, replay.setup(TestCards.standardCatalog()))
                .seat(Seat.FIRST, new CharacterOccupant(first))
                .seat(Seat.SECOND, new CharacterOccupant(ReplayAgent.of(replay)))
                .start();
        while (!watched.over()) {
            var turn = watched.deliberation().orElseThrow();
            var action = turn.search().get();
            assertEquals(action, turn.search().get(), "asked twice, the same answer");
            watched.decide(turn, action);
        }
        // then
        assertEquals(played.hash(), watched.hash());
        assertEquals(replay.actions(), watched.replay().actions());
        assertEquals(replay.actions().size(), first.applied());
    }

    @Test
    void aConcededMatchCannotBePlayedBackAndAnEndedOneHasNothingLeft() {
        var conceded = new Replay(RuleSet.STANDARD, 1, replayDeck(0), replayDeck(1), List.of(), OptionalInt.of(0));
        assertThrows(IllegalArgumentException.class, () -> ReplayAgent.of(conceded));
        var agent = ReplayAgent.of(new Replay(RuleSet.STANDARD, 1, replayDeck(0), replayDeck(1), List.of(),
                OptionalInt.empty()));
        assertThrows(IllegalStateException.class, () -> agent.choose(null, List.of()), "nothing left to play");
        assertTrue(agent.watches());
    }

    private static DeckList replayDeck(int player) {
        return DeckList.of(player == 0 ? TestCards.standardDeck0() : TestCards.standardDeck1());
    }
}
