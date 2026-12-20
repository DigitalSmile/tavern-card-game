package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganEnded;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganStarted;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.TurnStarted;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MulliganTest {

    private final Engine engine = new Engine();

    @Test
    void mulliganReplacesTheCardAtTheSameHandPosition() {
        // given: player 0 holds A(0), B(1); deck C(2) at the bottom, D(3) on top
        var state = Given.state()
                .hand(0, unit(1, 3), unit(2, 3))
                .deck(0, unit(3, 3), unit(4, 3))
                .hand(1, unit(5, 1))
                .mulliganOf(0, 2)
                .build();
        // when
        var events = engine.apply(state, new Mulligan(0));
        // then
        assertEquals(List.of(new MulliganSwapped(0, 0, 3, 0, 1)), events);
        assertArrayEquals(new int[]{3, 1}, state.cards(0, Zone.HAND));
        assertEquals(Zone.DECK, state.zoneOf(0));
        assertEquals(2, state.zoneSize(0, Zone.DECK));
        assertEquals(1, state.mulligansLeft(0));
        assertTrue(state.isMulliganBlacklisted(0, 1));
    }

    @Test
    void mulliganedCardIdIsNeverDrawnBackInTheSamePhase() {
        // given: a copy of the mulliganed card lies on top of the deck
        var state = Given.state()
                .hand(0, unit(1, 3))
                .deck(0, unit(2, 3), unit(1, 3))
                .hand(1, unit(5, 1))
                .mulliganOf(0, 3)
                .build();
        // when
        var events = engine.apply(state, new Mulligan(0));
        // then: the second card (id 2) is drawn, and no further mulligan can find a replacement
        assertEquals(new MulliganSwapped(0, 0, 1, 0, 2), events.getFirst());
        assertEquals(List.of(
                new MulliganSwapped(0, 0, 1, 0, 2),
                new MulliganEnded(0),
                new MulliganStarted(1, 0),
                new MulliganEnded(1),
                new TurnStarted(0)), events);
        assertEquals(Phase.PLAYING, state.phase());
    }

    @Test
    void mulliganWithoutEligibleReplacementIsIllegal() {
        // given: the deck only holds a copy of the hand card
        var state = Given.state()
                .hand(0, unit(1, 3))
                .deck(0, unit(1, 3))
                .hand(1, unit(5, 1))
                .mulliganOf(0, 3)
                .build();
        long before = state.hash();
        // when / then
        assertEquals(List.<Action>of(new EndMulligan()), engine.legalActions(state));
        var error = assertThrows(IllegalActionException.class, () -> engine.apply(state, new Mulligan(0)));
        assertTrue(error.reason().contains("replacement"), error.reason());
        assertEquals(before, state.hash());
    }

    @Test
    void usingTheLastMulliganHandsOverToTheOtherPlayer() {
        // given
        var state = Given.state()
                .hand(0, unit(1, 3))
                .deck(0, unit(2, 3))
                .hand(1, unit(5, 1))
                .deck(1, unit(6, 1))
                .mulliganOf(0, 1)
                .build();
        state.setMulligansLeft(1, 2);
        // when
        var events = engine.apply(state, new Mulligan(0));
        // then
        assertEquals(List.of(new MulliganSwapped(0, 0, 1, 0, 0), new MulliganEnded(0), new MulliganStarted(1, 2)),
                events);
        assertEquals(1, state.activePlayer());
        assertEquals(Phase.MULLIGAN, state.phase());
    }

    @Test
    void endMulliganOfTheSecondPlayerStartsTheRoundStartersTurn() {
        // given
        var state = Given.state()
                .hand(0, unit(1, 3))
                .hand(1, unit(5, 1))
                .deck(1, unit(6, 1))
                .round(1, 0)
                .mulliganOf(1, 2)
                .otherPlayerMulliganDone()
                .build();
        // when
        var events = engine.apply(state, new EndMulligan());
        // then
        assertEquals(List.of(new MulliganEnded(1), new TurnStarted(0)), events);
        assertEquals(Phase.PLAYING, state.phase());
        assertEquals(0, state.activePlayer());
        assertEquals(0, state.mulligansLeft(1));
    }

    @Test
    void legalMulligansCoverEveryHandCardWithAReplacement() {
        var state = Given.state()
                .hand(0, unit(1, 3), unit(2, 3))
                .deck(0, unit(1, 3))
                .hand(1, unit(5, 1))
                .mulliganOf(0, 2)
                .build();
        // card id 1 has no replacement (the deck only holds another id-1 card), card id 2 has
        assertEquals(List.of(new Mulligan(1), new EndMulligan()), engine.legalActions(state));
    }

    @Test
    void cannotMulliganOutsideTheOwnHandOrPhase() {
        var mulligan = Given.state()
                .hand(0, unit(1, 3)).deck(0, unit(2, 3))
                .hand(1, unit(5, 1)).deck(1, unit(6, 1))
                .mulliganOf(0, 2).build();
        assertThrows(IllegalActionException.class, () -> engine.apply(mulligan, new Mulligan(2)));
        assertThrows(IllegalActionException.class, () -> engine.apply(mulligan, new Mulligan(1)));
        assertThrows(IllegalActionException.class, () -> engine.apply(mulligan, new Mulligan(99)));

        var turn = Given.state().hand(0, unit(1, 3)).deck(0, unit(2, 3)).hand(1, unit(5, 1)).turnOf(0).build();
        assertThrows(IllegalActionException.class, () -> engine.apply(turn, new Mulligan(0)));
        assertThrows(IllegalActionException.class, () -> engine.apply(turn, new EndMulligan()));
    }

    @Test
    void zeroMulligansLeftOnlyAllowsEndMulligan() {
        var state = Given.state()
                .hand(0, unit(1, 3)).deck(0, unit(2, 3))
                .hand(1, unit(5, 1))
                .mulliganOf(0, 0).build();
        assertEquals(List.<Action>of(new EndMulligan()), engine.legalActions(state));
        assertThrows(IllegalActionException.class, () -> engine.apply(state, new Mulligan(0)));
    }
}
