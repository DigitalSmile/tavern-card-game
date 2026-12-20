package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.Passed;
import io.github.digitalsmile.tavern.rules.event.Event.TurnEnded;
import io.github.digitalsmile.tavern.rules.event.Event.TurnStarted;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.artifact;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnTest {

    private final Engine engine = new Engine();

    @Test
    void playingAUnitPutsItOnTheRowAndEndsTheTurn() {
        // given
        var state = Given.state().hand(0, unit(1, 5), unit(2, 2)).hand(1, unit(3, 3)).turnOf(0).build();
        // when
        var events = engine.apply(state, new PlayCard(0, Row.RANGED, 0));
        // then
        assertEquals(List.of(new CardPlayed(0, 0, 1, Row.RANGED, 0), new TurnEnded(0), new TurnStarted(1)), events);
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertEquals(5, state.score(0));
        assertEquals(1, state.activePlayer());
    }

    @Test
    void playInsertsAtTheChosenPosition() {
        // given
        var state = Given.state()
                .melee(0, unit(1, 1), unit(2, 2))
                .hand(0, unit(3, 3))
                .hand(1, unit(4, 4))
                .turnOf(0).build();
        // when
        engine.apply(state, new PlayCard(2, Row.MELEE, 1));
        // then
        assertArrayEquals(new int[]{0, 2, 1}, state.cards(0, Zone.MELEE));
    }

    @Test
    void playerKeepsTheTurnAfterTheOpponentPassed() {
        // given
        var state = Given.state().hand(0, unit(1, 5), unit(2, 2)).hand(1, unit(3, 3)).passed(1).turnOf(0).build();
        // when
        var events = engine.apply(state, new PlayCard(0, Row.MELEE, 0));
        // then
        assertEquals(List.of(new CardPlayed(0, 0, 1, Row.MELEE, 0), new TurnEnded(0), new TurnStarted(0)), events);
        assertEquals(0, state.activePlayer());
    }

    @Test
    void passHandsTheRoundToTheOpponent() {
        // given
        var state = Given.state().hand(0, unit(1, 5)).hand(1, unit(3, 3), unit(4, 4)).turnOf(0).build();
        // when
        var events = engine.apply(state, new Pass());
        // then
        assertEquals(List.of(new Passed(0, false), new TurnEnded(0), new TurnStarted(1)), events);
        assertTrue(state.hasPassed(0));
        // and the opponent keeps playing
        engine.apply(state, new PlayCard(1, Row.MELEE, 0));
        assertEquals(1, state.activePlayer());
    }

    @Test
    void playerWithAnEmptyHandIsPassedAutomatically() {
        // given
        var state = Given.state().hand(0, unit(1, 5), unit(2, 2)).melee(1, unit(3, 3)).turnOf(0).build();
        // when
        var events = engine.apply(state, new PlayCard(0, Row.MELEE, 0));
        // then
        assertEquals(List.of(
                new CardPlayed(0, 0, 1, Row.MELEE, 0), new TurnEnded(0),
                new TurnStarted(1), new Passed(1, true), new TurnEnded(1),
                new TurnStarted(0)), events);
        assertTrue(state.hasPassed(1));
        assertEquals(0, state.activePlayer());
    }

    @Test
    void fullRowCannotTakeMoreCards() {
        // given
        var nine = IntStream.range(0, 9).mapToObj(i -> unit(10 + i, 1)).toArray(CardDef[]::new);
        var state = Given.state().melee(0, nine).hand(0, unit(1, 5)).hand(1, unit(2, 2)).turnOf(0).build();
        long before = state.hash();
        // when
        var legal = engine.legalActions(state);
        // then
        assertEquals(List.<Action>of(new PlayCard(9, Row.RANGED, 0), new Pass()), legal);
        var error = assertThrows(IllegalActionException.class,
                () -> engine.apply(state, new PlayCard(9, Row.MELEE, 0)));
        assertTrue(error.reason().contains("full"), error.reason());
        assertEquals(before, state.hash());
    }

    @Test
    void positionMustBeInsideTheRow() {
        var state = Given.state().melee(0, unit(1, 1)).hand(0, unit(2, 2)).hand(1, unit(3, 3)).turnOf(0).build();
        assertThrows(IllegalActionException.class, () -> engine.apply(state, new PlayCard(1, Row.MELEE, 2)));
        assertThrows(IllegalActionException.class, () -> engine.apply(state, new PlayCard(1, Row.MELEE, -1)));
        assertFalse(engine.isLegal(state, new PlayCard(1, Row.RANGED, 1)));
        assertTrue(engine.isLegal(state, new PlayCard(1, Row.MELEE, 1)));
    }

    @Test
    void legalActionsListEveryPositionOfEveryRowThenPass() {
        var state = Given.state().melee(0, unit(1, 1), unit(2, 2)).hand(0, unit(3, 3)).hand(1, unit(4, 4))
                .turnOf(0).build();
        assertEquals(List.<Action>of(
                new PlayCard(2, Row.MELEE, 0),
                new PlayCard(2, Row.MELEE, 1),
                new PlayCard(2, Row.MELEE, 2),
                new PlayCard(2, Row.RANGED, 0),
                new Pass()), engine.legalActions(state));
    }

    @Test
    void specialsAndArtifactsAreNotPlayableInM1() {
        // given
        var state = Given.state().hand(0, special(1), artifact(2)).hand(1, unit(3, 3)).turnOf(0).build();
        // then
        assertEquals(List.<Action>of(new Pass()), engine.legalActions(state));
        var error = assertThrows(IllegalActionException.class,
                () -> engine.apply(state, new PlayCard(0, Row.MELEE, 0)));
        assertTrue(error.reason().contains("SPECIAL"), error.reason());
    }

    @Test
    void vanillaCardsHaveNoOrdersOrChoicesAndTheTurnCannotEndBeforeAPlay() {
        var state = Given.state().melee(0, unit(1, 1)).hand(0, unit(2, 2)).hand(1, unit(3, 3)).turnOf(0).build();
        long before = state.hash();
        var expected = List.of("play a card or pass first", "has no order", "has no script",
                "no choice is pending");
        var actions = List.of(new EndTurn(), new UseOrder(0), new UseLeader(), new Choose(List.of(0)));
        for (int i = 0; i < actions.size(); i++) {
            var action = actions.get(i);
            assertFalse(engine.legalActions(state).contains(action));
            var error = assertThrows(IllegalActionException.class, () -> engine.apply(state, action));
            assertTrue(error.reason().contains(expected.get(i)), error.reason());
            assertEquals(action, error.action());
        }
        assertEquals(before, state.hash());
    }

    @Test
    void onlyOwnHandCardsCanBePlayed() {
        var state = Given.state().melee(0, unit(1, 1)).hand(0, unit(2, 2)).hand(1, unit(3, 3)).turnOf(0).build();
        assertThrows(IllegalActionException.class, () -> engine.apply(state, new PlayCard(0, Row.MELEE, 0)));
        assertThrows(IllegalActionException.class, () -> engine.apply(state, new PlayCard(2, Row.MELEE, 0)));
        assertThrows(IllegalActionException.class, () -> engine.apply(state, new PlayCard(7, Row.MELEE, 0)));
    }
}
