package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.ArmorChanged;
import io.github.digitalsmile.gwent.rules.event.Event.CardMoved;
import io.github.digitalsmile.gwent.rules.event.Event.DrawSkipped;
import io.github.digitalsmile.gwent.rules.event.Event.MatchEnded;
import io.github.digitalsmile.gwent.rules.event.Event.PowerChanged;
import io.github.digitalsmile.gwent.rules.event.Event.RoundEnded;
import io.github.digitalsmile.gwent.rules.event.Event.RoundStarted;
import io.github.digitalsmile.gwent.rules.event.PowerChangeCause;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.Outcome;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoundTest {

    private final Engine engine = new Engine();

    /// Player 0: melee unit (instance 0) of power `power0`, one hand card, five deck cards;
    /// player 1 likewise (melee unit is instance 7) with `power1` and already passed.
    /// Player 1 started `round`, player 0 is to act.
    private static Given board(int power0, int power1, int round) {
        return Given.state()
                .melee(0, unit(1, power0)).hand(0, unit(2, 1))
                .deck(0, unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1), unit(7, 1))
                .melee(1, unit(11, power1)).hand(1, unit(12, 1))
                .deck(1, unit(13, 1), unit(14, 1), unit(15, 1), unit(16, 1), unit(17, 1))
                .passed(1)
                .round(round, 1)
                .turnOf(0);
    }

    @Test
    void higherScoreWinsTheRoundAndStartsTheNext() {
        // given
        var state = board(5, 3, 1).build();
        // when
        var events = engine.apply(state, new Pass());
        // then
        assertTrue(events.contains(new RoundEnded(1, 5, 3, Outcome.PLAYER_0_WINS, 1, 0)));
        assertTrue(events.contains(new RoundStarted(2, 0)));
        assertEquals(1, state.roundWins(0));
        assertEquals(0, state.roundWins(1));
        assertEquals(5, state.roundScore(1, 0));
        assertEquals(3, state.roundScore(1, 1));
        assertEquals(2, state.round());
        assertEquals(Phase.MULLIGAN, state.phase());
        assertEquals(0, state.activePlayer());
        assertEquals(0, state.roundStarter());
        assertFalse(state.hasPassed(0));
        assertFalse(state.hasPassed(1));
    }

    @Test
    void boardCardsGoToTheGraveyardAtRoundEnd() {
        // given
        var state = board(5, 3, 1).build();
        // when
        var events = engine.apply(state, new Pass());
        // then
        assertTrue(events.contains(new CardMoved(0, 0, Zone.MELEE, 0, Zone.GRAVEYARD, 0)));
        assertTrue(events.contains(new CardMoved(7, 1, Zone.MELEE, 1, Zone.GRAVEYARD, 0)));
        assertArrayEquals(new int[]{0}, state.cards(0, Zone.GRAVEYARD));
        assertArrayEquals(new int[]{7}, state.cards(1, Zone.GRAVEYARD));
        assertEquals(0, state.score(0) + state.score(1));
    }

    @Test
    void secondRoundDrawsThreeAndGrantsTwoMulligans() {
        // given
        var state = board(5, 3, 1).build();
        // when
        engine.apply(state, new Pass());
        // then
        assertEquals(4, state.zoneSize(0, Zone.HAND));
        assertEquals(4, state.zoneSize(1, Zone.HAND));
        assertEquals(2, state.zoneSize(0, Zone.DECK));
        assertEquals(2, state.mulligansLeft(0));
        assertEquals(2, state.mulligansLeft(1));
    }

    @Test
    void tieGivesBothARoundWinAndTheOtherPlayerStartsTheNextRound() {
        // given: player 1 started round 1
        var state = board(4, 4, 1).build();
        // when
        var events = engine.apply(state, new Pass());
        // then
        assertTrue(events.contains(new RoundEnded(1, 4, 4, Outcome.DRAW, 1, 1)));
        assertTrue(events.contains(new RoundStarted(2, 0)));
        assertEquals(0, state.roundStarter());
    }

    @Test
    void tieWithoutTheTieRuleGivesNobodyAWin() {
        var rules = new RuleSet(2, 3, 9, 10, 10, 3, 3, 2, 2, 1, false, 25, 13, 150, 2, 1, 1);
        var state = board(4, 4, 1).rules(rules).build();
        engine.apply(state, new Pass());
        assertEquals(0, state.roundWins(0) + state.roundWins(1));
    }

    @Test
    void cardsLeavingTheBoardResetPowerAndArmor() {
        // given
        var state = board(5, 3, 1).build();
        state.setPower(0, 9);
        state.setArmor(7, 2);
        // when
        var events = engine.apply(state, new Pass());
        // then
        assertTrue(events.contains(new RoundEnded(1, 9, 3, Outcome.PLAYER_0_WINS, 1, 0)));
        assertTrue(events.contains(new PowerChanged(0, 9, 5, PowerChangeCause.RESET)));
        assertTrue(events.contains(new ArmorChanged(7, 2, 0, PowerChangeCause.RESET)));
        assertEquals(5, state.power(0));
        assertEquals(0, state.armor(7));
    }

    @Test
    void fullHandSkipsRoundDrawsAndGrantsExtraMulligans() {
        // given: player 0 holds nine cards and wins round 1
        var state = Given.state()
                .melee(0, unit(1, 5))
                .hand(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1), unit(7, 1), unit(8, 1),
                        unit(9, 1), unit(10, 1))
                .deck(0, unit(30, 1), unit(31, 1), unit(32, 1))
                .hand(1, unit(12, 1)).deck(1, unit(13, 1), unit(14, 1), unit(15, 1))
                .passed(1).turnOf(0).build();
        // when
        var events = engine.apply(state, new Pass());
        // then
        long skipped = events.stream()
                .filter(e -> e.equals(new DrawSkipped(0, DrawSkipped.Reason.HAND_FULL)))
                .count();
        assertEquals(2, skipped);
        assertEquals(10, state.zoneSize(0, Zone.HAND));
        assertEquals(2, state.zoneSize(0, Zone.DECK));
        assertEquals(4, state.mulligansLeft(0));
        assertEquals(2, state.mulligansLeft(1));
    }

    @Test
    void mulliganBlacklistIsClearedAtRoundStart() {
        var state = board(5, 3, 1).build();
        state.blacklistForMulligan(0, 2);
        engine.apply(state, new Pass());
        assertFalse(state.isMulliganBlacklisted(0, 2));
    }

    @Test
    void secondRoundWinEndsTheMatch() {
        // given
        var state = board(5, 3, 2).roundWins(1, 0).build();
        // when
        var events = engine.apply(state, new Pass());
        // then
        assertEquals(new MatchEnded(Outcome.PLAYER_0_WINS, 2, 0), events.getLast());
        assertEquals(Phase.MATCH_OVER, state.phase());
        assertEquals(Optional.of(Outcome.PLAYER_0_WINS), state.result());
        assertTrue(state.isOver());
        assertEquals(List.of(), engine.legalActions(state));
        assertThrows(IllegalActionException.class, () -> engine.apply(state, new Pass()));
    }

    @Test
    void bothReachingTwoWinsIsADraw() {
        var state = board(4, 4, 2).roundWins(1, 1).build();
        var events = engine.apply(state, new Pass());
        assertEquals(new MatchEnded(Outcome.DRAW, 2, 2), events.getLast());
        assertEquals(Optional.of(Outcome.DRAW), state.result());
    }

    @Test
    void matchEndsAfterTheLastRoundEvenWithoutEnoughWins() {
        var rules = new RuleSet(2, 3, 9, 10, 10, 3, 3, 2, 2, 1, false, 25, 13, 150, 2, 1, 1);
        var state = board(4, 4, 3).rules(rules).roundWins(1, 0).build();
        List<Event> events = engine.apply(state, new Pass());
        assertEquals(new MatchEnded(Outcome.PLAYER_0_WINS, 1, 0), events.getLast());
    }

    @Test
    void roundLoserDoesNotStartTheNextRound() {
        var state = board(2, 3, 1).build();
        engine.apply(state, new Pass());
        assertEquals(1, state.roundStarter());
        assertEquals(1, state.activePlayer());
    }
}
