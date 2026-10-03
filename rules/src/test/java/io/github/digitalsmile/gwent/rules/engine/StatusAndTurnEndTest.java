package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardKept;
import io.github.digitalsmile.gwent.rules.event.Event.CardSummoned;
import io.github.digitalsmile.gwent.rules.event.Event.ChoiceRequested;
import io.github.digitalsmile.gwent.rules.event.Event.TurnEnded;
import io.github.digitalsmile.gwent.rules.event.Event.TurnStarted;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestScripts;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Turn-end processing, timers, Bleeding/Vitality, Resilience, Disloyal, Summon and multi-pick
/// choices through the engine. Ids: player 0's cards in the order added, then player 1's.
class StatusAndTurnEndTest {

    private final Engine engine = TestScripts.engine();

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    @Test
    void bleedingTicksAtTheEndOfItsControllersTurnIgnoringArmor() {
        // p0: 0 leech, 1, 2 | p1: 3 (5, armor 3), 4, 5, 6
        var state = Given.state().hand(0, TestScripts.LEECH, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1), unit(6, 1)).build();
        state.setArmor(3, 3);
        apply(state, new PlaySpecial(0));
        apply(state, new Choose(List.of(3)));
        assertEquals(-2, state.vitality(3));
        assertEquals(5, state.power(3), "not on the leech's turn");
        apply(state, new PlayCard(4, Row.MELEE, 1));
        assertEquals(List.of(4, 3, -1), List.of(state.power(3), state.armor(3), state.vitality(3)));
        apply(state, new PlayCard(1, Row.MELEE, 0));
        apply(state, new PlayCard(5, Row.MELEE, 2));
        assertEquals(List.of(3, 0), List.of(state.power(3), state.vitality(3)), "Bleeding (2) ran out");
    }

    @Test
    void turnEndAbilitiesFireOnTheOwnersTurnsIncludingAPassButNotWhenLocked() {
        // p0: 0 grower (board), 1, 2 | p1: 3, 4, 5
        var state = Given.state().melee(0, TestScripts.GROWER).hand(0, unit(1, 1), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1), unit(5, 1)).build();
        apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(4, state.power(0));
        apply(state, new PlayCard(3, Row.MELEE, 0));
        assertEquals(4, state.power(0));
        apply(state, new Pass());
        assertEquals(5, state.power(0), "passing ends the turn too");
        state.addStatus(0, Status.LOCK);
        apply(state, new PlayCard(4, Row.MELEE, 1));
        assertEquals(5, state.power(0));
    }

    @Test
    void aTimerCountsDownOwnTurnsAndTriggersOnce() {
        // p0: 0 hourglass, 1, 2, deck 3, 4 | p1: 5, 6, 7
        var state = Given.state().hand(0, TestScripts.HOURGLASS, unit(1, 1), unit(2, 1)).deck(0, unit(9, 1), unit(10, 1))
                .hand(1, unit(5, 1), unit(6, 1), unit(7, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(1, state.timer(0));
        apply(state, new PlayCard(5, Row.MELEE, 0));
        apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(0, state.timer(0));
        assertEquals(Zone.HAND, state.zoneOf(4), "Timer 2: drew the top card");
        apply(state, new PlayCard(6, Row.MELEE, 1));
        apply(state, new PlayCard(2, Row.MELEE, 2));
        assertEquals(Zone.DECK, state.zoneOf(3), "a timer triggers once");
    }

    @Test
    void aChoiceAtTurnEndHoldsTheTurnUntilAnswered() {
        // p0: 0 sniper (board), 1, 2 | p1: 3 (5), 4, 5
        var state = Given.state().melee(0, TestScripts.SNIPER).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        var events = apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(new ChoiceRequested(0, 0, List.of(3)), events.getLast());
        assertTrue(state.endingTurn());
        assertEquals(List.of(new Choose(List.of(3))), engine.legalActions(state));
        var answered = apply(state, new Choose(List.of(3)));
        assertEquals(4, state.power(3));
        assertFalse(state.endingTurn());
        assertEquals(List.of(new TurnEnded(0), new TurnStarted(1)), answered.subList(answered.size() - 2, answered.size()));
    }

    @Test
    void resilientUnitsStayForTheNextRoundAtBasePower() {
        // decks keep round 2 from auto-passing to its end
        var state = Given.state().melee(0, TestScripts.STALWART).hand(0, unit(1, 1)).deck(0, unit(5, 1), unit(6, 1))
                .deck(1, unit(7, 1), unit(8, 1)).passed(1).build();
        state.addStatus(0, Status.RESILIENCE);
        state.setPower(0, 9);
        state.setArmor(0, 2);
        var events = apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(2, state.round());
        assertTrue(events.contains(new CardKept(0, 0, Zone.MELEE)));
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertEquals(List.of(4, 0), List.of(state.power(0), state.armor(0)));
        assertFalse(state.hasStatus(0, Status.RESILIENCE));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
    }

    @Test
    void disloyalUnitsGoToTheOpponentsSideButActForTheirPlayer() {
        // p0: 0 defector, 1, 2 (2) on board | p1: 3
        var state = Given.state().hand(0, TestScripts.DEFECTOR, unit(1, 1)).melee(0, unit(2, 2)).hand(1, unit(3, 1))
                .build();
        var legal = engine.legalActions(state);
        assertTrue(legal.contains(new PlayCard(0, Row.MELEE, 0)));
        assertFalse(legal.contains(new PlayCard(0, Row.MELEE, 1)), "the opponent's melee row is empty");
        apply(state, new PlayCard(0, Row.RANGED, 0));
        assertEquals(1, state.sideOf(0));
        assertTrue(state.hasStatus(0, Status.SPYING));
        assertEquals(List.of(2), state.pendingChoice().orElseThrow().options(), "allied = the player's units");
        apply(state, new Choose(List.of(2)));
        assertEquals(4, state.power(2));
        assertEquals(3, state.score(1), "its power counts for the side it is on");
    }

    @Test
    void summonedCardsComeFromTheDeckWithoutDeploy() {
        // p0: 0 caller, 1, deck 2 caller, 3 other, 4 caller | p1: 5
        var state = Given.state().hand(0, TestScripts.CALLER, unit(1, 1))
                .deck(0, TestScripts.CALLER, unit(3, 1), TestScripts.CALLER).hand(1, unit(5, 1)).build();
        var events = apply(state, new PlayCard(0, Row.MELEE, 0));
        assertTrue(events.contains(new CardSummoned(2, TestScripts.CALLER.id(), 0, Row.MELEE, 1)));
        assertTrue(events.contains(new CardSummoned(4, TestScripts.CALLER.id(), 0, Row.MELEE, 2)));
        assertEquals(Zone.DECK, state.zoneOf(3));
        assertEquals(3, state.zoneSize(0, Zone.MELEE), "summoned copies do not summon again");
    }

    @Test
    void multiPickChoicesTakeDistinctTargetsAndStopWhenNoneAreLeft() {
        // p0: 0 volley, 1 volley, 2 | p1: 3, 4, 5 (3 each), 6, 7
        var state = Given.state().hand(0, TestScripts.VOLLEY, TestScripts.VOLLEY, unit(2, 1))
                .melee(1, unit(3, 3), unit(4, 3), unit(5, 3)).hand(1, unit(6, 1), unit(7, 1)).build();
        apply(state, new PlaySpecial(0));
        assertEquals(List.of(3, 4, 5), state.pendingChoice().orElseThrow().options());
        apply(state, new Choose(List.of(4)));
        assertEquals(List.of(3, 5), state.pendingChoice().orElseThrow().options());
        apply(state, new Choose(List.of(3)));
        assertEquals(List.of(2, 2, 3), List.of(state.power(3), state.power(4), state.power(5)));
        assertEquals(1, state.activePlayer());

        var lonely = Given.state().hand(0, TestScripts.VOLLEY, unit(2, 1)).melee(1, unit(3, 3)).hand(1, unit(4, 1))
                .build();
        apply(lonely, new PlaySpecial(0));
        apply(lonely, new Choose(List.of(2)));
        assertTrue(lonely.pendingChoice().isEmpty(), "no second option: the ability ends");
        assertEquals(1, lonely.activePlayer());
    }
}
