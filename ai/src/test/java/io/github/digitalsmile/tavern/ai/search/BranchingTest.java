package io.github.digitalsmile.tavern.ai.search;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BranchingTest {

    private final Engine engine = new Engine();

    @Test
    void identicalHandCardsAreTriedOnce() {
        // given: two identical 3s (ids 0 and 1) and a 4 (id 2), empty board
        var state = Given.state().hand(0, unit(1, 3), unit(1, 3), unit(2, 4)).hand(1, unit(9, 1)).build();
        // when
        var pruned = Branching.prune(state, engine.legalActions(state));
        // then
        assertEquals(List.of(new PlayCard(0, Row.MELEE, 0), new PlayCard(0, Row.RANGED, 0),
                new PlayCard(2, Row.MELEE, 0), new PlayCard(2, Row.RANGED, 0), new Pass()), pruned);
    }

    @Test
    void aBoostedCopyIsNotIdentical() {
        var state = Given.state().hand(0, unit(1, 3), unit(1, 3)).hand(1, unit(9, 1)).build();
        state.setPower(1, 5);
        var pruned = Branching.prune(state, engine.legalActions(state));
        assertTrue(pruned.contains(new PlayCard(1, Row.MELEE, 0)));
    }

    @Test
    void rowPositionsAreTheEndsAndTheMiddle() {
        // given: five units on the melee row, two on the ranged row
        var state = Given.state().hand(0, unit(1, 3))
                .melee(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1))
                .ranged(0, unit(7, 1), unit(8, 1)).hand(1, unit(9, 1)).build();
        // when
        var plays = Branching.prune(state, engine.legalActions(state)).stream()
                .filter(PlayCard.class::isInstance).toList();
        // then
        assertEquals(List.of(new PlayCard(0, Row.MELEE, 0), new PlayCard(0, Row.MELEE, 2),
                new PlayCard(0, Row.MELEE, 5), new PlayCard(0, Row.RANGED, 0), new PlayCard(0, Row.RANGED, 1),
                new PlayCard(0, Row.RANGED, 2)), plays);
    }

    @Test
    void cardPlaysComeFirstAndPassingLast() {
        var state = Given.state().hand(0, special(1), unit(2, 3)).build();
        List<Action> legal = List.of(new Pass(), new EndTurn(), new UseLeader(), new UseOrder(7),
                new PlaySpecial(0), new PlayCard(1, Row.MELEE, 0));
        assertEquals(List.of(new PlaySpecial(0), new PlayCard(1, Row.MELEE, 0), new UseOrder(7), new UseLeader(),
                new EndTurn(), new Pass()), Branching.prune(state, legal));
    }
}
