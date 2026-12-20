package io.github.digitalsmile.tavern.rules.query;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.artifact;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardTest {

    // p0: 0,1,2 melee; 3 ranged; 4 hand | p1: 5 melee (5), 6 ranged (5)
    private final GameState state = Given.state()
            .melee(0, unit(1, 3), unit(2, 7), unit(3, 7)).ranged(0, unit(4, 1)).hand(0, unit(5, 9))
            .melee(1, unit(6, 5)).ranged(1, unit(7, 5)).build();

    @Test
    void unitsAreListedInBoardOrder() {
        assertEquals(List.of(0, 1, 2, 3), Board.units(state, 0));
        assertEquals(List.of(0, 1, 2, 3, 5, 6), Board.units(state));
        assertEquals(List.of(3), Board.row(state, 0, Row.RANGED));
    }

    @Test
    void adjacentUnitsLeftFirst() {
        assertEquals(List.of(0, 2), Board.adjacent(state, 1));
        assertEquals(List.of(1), Board.adjacent(state, 0));
        assertEquals(List.of(), Board.adjacent(state, 3));
        assertEquals(List.of(), Board.adjacent(state, 4), "hand cards have no neighbours");
    }

    @Test
    void leftAndRightOfAUnit() {
        assertEquals(List.of(Optional.of(0), Optional.of(2)), List.of(Board.leftOf(state, 1), Board.rightOf(state, 1)));
        assertEquals(Optional.empty(), Board.leftOf(state, 0), "left end");
        assertEquals(Optional.empty(), Board.rightOf(state, 2), "right end");
        assertEquals(List.of(Optional.empty(), Optional.empty()), List.of(Board.leftOf(state, 3), Board.rightOf(state, 3)));
        assertEquals(List.of(Optional.empty(), Optional.empty()), List.of(Board.leftOf(state, 4), Board.rightOf(state, 4)),
                "hand cards have no neighbours");
    }

    @Test
    void neighboursByPositionAmongARowsUnits() {
        var units = List.of(5, 6, 7);
        assertEquals(List.of(-1, 5, 6), List.of(Board.leftAt(units, 0), Board.leftAt(units, 1), Board.leftAt(units, 2)));
        assertEquals(List.of(6, 7, -1), List.of(Board.rightAt(units, 0), Board.rightAt(units, 1), Board.rightAt(units, 2)));
        assertEquals(List.of(-1, -1), List.of(Board.leftAt(units, -1), Board.rightAt(units, -1)), "not among the units");
    }

    @Test
    void aCardThatIsNoUnitIsNobodysNeighbour() {
        // p0: 0 melee, 1 artifact melee, 2 melee
        var withArtifact = Given.state().melee(0, unit(1, 1), artifact(2), unit(3, 1)).build();
        assertEquals(List.of(2), Board.adjacent(withArtifact, 0));
        assertEquals(Optional.of(0), Board.leftOf(withArtifact, 2));
        assertEquals(List.of(), Board.adjacent(withArtifact, 1));
        assertEquals(List.of(Optional.empty(), Optional.empty()),
                List.of(Board.leftOf(withArtifact, 1), Board.rightOf(withArtifact, 1)));
    }

    @Test
    void highestAndLowestKeepTies() {
        assertEquals(List.of(1, 2), Board.highestPower(state, Board.units(state, 0)));
        assertEquals(List.of(3), Board.lowestPower(state, Board.units(state, 0)));
        assertEquals(List.of(5, 6), Board.highestPower(state, Board.units(state, 1)));
        assertEquals(List.of(), Board.highestPower(state, List.of()));
    }

    @Test
    void locationAndBoost() {
        assertTrue(Board.isOnBoard(state, 0));
        assertFalse(Board.isOnBoard(state, 4));
        assertEquals(Optional.of(Row.RANGED), Board.rowOf(state, 3));
        assertFalse(Board.isBoosted(state, 0));
        state.setPower(0, 4);
        assertTrue(Board.isBoosted(state, 0));
    }

    @Test
    void nonUnitsOnARowAreNotUnits() {
        var withArtifact = Given.state().melee(0, unit(1, 1), special(2)).build();
        assertEquals(List.of(0), Board.units(withArtifact, 0));
    }
}
