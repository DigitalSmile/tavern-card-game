package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.event.Event.Conceded;
import io.github.digitalsmile.tavern.rules.event.Event.MatchEnded;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.invariant.InvariantChecker;
import io.github.digitalsmile.tavern.rules.replay.ReplayFormat;
import io.github.digitalsmile.tavern.rules.replay.ReplayRecorder;
import io.github.digitalsmile.tavern.rules.replay.ReplayRunner;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A concession (ADR 0095): the match ends at once and the other player wins.
class ConcedeTest {

    private final Engine engine = new Engine();
    private final MatchSetup setup = new MatchSetup(RuleSet.STANDARD, 3, TestCards.standardDeck0(),
            TestCards.standardDeck1());

    private GameState newMatch() {
        return engine.newMatch(setup).state();
    }

    @Test
    void eitherPlayerMayConcedeAndTheOtherWins() {
        for (int player : new int[]{0, 1}) {
            // given
            var state = newMatch();
            // when
            var events = engine.concede(state, player);
            // then
            var result = player == 0 ? Outcome.PLAYER_1_WINS : Outcome.PLAYER_0_WINS;
            assertEquals(List.of(new Conceded(player), new MatchEnded(result, 0, 0)), events);
            assertEquals(Phase.MATCH_OVER, state.phase());
            assertEquals(Optional.of(result), state.result());
            assertTrue(engine.legalActions(state).isEmpty());
            InvariantChecker.requireValid(state);
        }
    }

    @Test
    void aConcessionClosesAPendingChoiceAndKeepsTheRoundsWon() {
        // given
        var state = newMatch();
        int card = state.cards(0, Zone.HAND)[0];
        state.setPendingChoice(new PendingChoice(0, List.of(card), card, 0, Zone.HAND, 0));
        // when
        engine.concede(state, state.activePlayer());
        // then
        assertTrue(state.pendingChoice().isEmpty());
        assertThrows(IllegalActionException.class, () -> engine.apply(state, new EndMulligan()));
    }

    @Test
    void nobodyConcedesAFinishedMatch() {
        var state = newMatch();
        engine.concede(state, 0);
        assertThrows(IllegalStateException.class, () -> engine.concede(state, 1));
        assertThrows(IllegalArgumentException.class, () -> engine.concede(newMatch(), 2));
    }

    @Test
    void aConcededMatchReplaysToTheSameState() {
        // given
        var state = newMatch();
        var recorder = new ReplayRecorder(setup);
        engine.apply(state, new EndMulligan());
        recorder.record(new EndMulligan());
        engine.concede(state, 1);
        recorder.concede(1);
        // when
        var replay = ReplayFormat.parse(ReplayFormat.write(recorder.toReplay()));
        var replayed = new ReplayRunner(engine, TestCards.standardCatalog()).run(replay, true);
        // then
        assertEquals(state.hash(), replayed.hash());
        assertEquals(Optional.of(Outcome.PLAYER_0_WINS), replayed.finalState().result());
        assertThrows(IllegalStateException.class, () -> recorder.record(new EndMulligan()));
    }
}
