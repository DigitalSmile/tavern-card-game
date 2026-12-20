package io.github.digitalsmile.tavern.ai.tree;

import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ActionKeyTest {

    @Test
    void identicalCardsAreOneKey() {
        // given: two copies of a 3 (ids 0, 1) and a 4 (id 2) in hand
        var three = unit(5, 3);
        var state = Given.state().hand(0, three, three, unit(6, 4)).build();
        // then
        assertEquals(ActionKey.of(state, 0, new PlayCard(0, Row.MELEE, 0)),
                ActionKey.of(state, 0, new PlayCard(1, Row.MELEE, 0)));
        assertNotEquals(ActionKey.of(state, 0, new PlayCard(0, Row.MELEE, 0)),
                ActionKey.of(state, 0, new PlayCard(2, Row.MELEE, 0)));
        assertNotEquals(ActionKey.of(state, 0, new PlayCard(0, Row.MELEE, 0)),
                ActionKey.of(state, 0, new PlayCard(0, Row.RANGED, 0)));
    }

    @Test
    void aCardHiddenFromTheActorIsOnlyItsPlace() {
        // given: player 1 holds a 9 (id 1) and a 2 (id 2)
        var state = Given.state().hand(0, unit(5, 3)).hand(1, unit(6, 9), unit(7, 2)).build();
        // then: player 1 tells its cards apart, player 0 does not
        assertNotEquals(ActionKey.of(state, 1, new PlayCard(1, Row.MELEE, 0)),
                ActionKey.of(state, 1, new PlayCard(2, Row.MELEE, 0)));
        var hidden = (ActionKey.Played) ActionKey.of(state, 0, new PlayCard(1, Row.MELEE, 0));
        assertEquals(new ActionKey.Card(-1, 0, 0, 0, 1, Zone.HAND, -1), hidden.card());
        assertEquals(hidden, ActionKey.of(state, 0, new PlayCard(2, Row.MELEE, 0)));
    }

    @Test
    void aBoardUnitKeepsItsPlace() {
        // given: two identical units on the melee row (ids 0, 1)
        var three = unit(5, 3);
        var state = Given.state().melee(0, three, three).build();
        // then
        assertNotEquals(ActionKey.of(state, 0, new UseOrder(0)), ActionKey.of(state, 0, new UseOrder(1)));
    }

    @Test
    void actionsWithoutCardsAreThemselves() {
        var state = Given.state().hand(0, unit(5, 3)).build();
        assertInstanceOf(ActionKey.Plain.class, ActionKey.of(state, 0, new Pass()));
        assertEquals(ActionKey.of(state, 0, new EndTurn()), ActionKey.of(state, 1, new EndTurn()));
    }
}
