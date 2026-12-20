package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.hash.Fnv1a64;
import io.github.digitalsmile.tavern.rules.hash.Hash64;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TurnStateTest {

    @Test
    void theMatchStartsInSetupWithNobodyToAct() {
        var flow = new TurnState();
        assertEquals(Phase.SETUP, flow.phase);
        assertEquals(List.of(-1, -1, -1), List.of(flow.activePlayer, flow.firstPlayer, flow.roundStarter));
        assertEquals(List.of(0, 0), List.of(flow.round, flow.turn));
        assertNull(flow.result);
    }

    @Test
    void aCopyCopiesTheTurnsLog() {
        var flow = new TurnState();
        flow.ordersThisTurn.add(4);
        var copy = flow.copy();
        copy.ordersThisTurn.add(5);
        copy.patienceGrowth[1] = 2;
        copy.turn = 3;
        assertArrayEquals(new int[]{4}, flow.ordersThisTurn.toArray());
        assertArrayEquals(new int[]{0, 0}, flow.patienceGrowth);
        assertEquals(0, flow.turn);
    }

    @Test
    void eachPartHashesOnlyItsOwnFields() {
        List<BiConsumer<TurnState, Hash64>> parts = List.of(TurnState::hashFlow, TurnState::hashResult,
                TurnState::hashTurnLog);
        var base = new TurnState();
        var turned = base.copy();
        turned.endingTurn = true;
        var over = base.copy();
        over.result = Outcome.DRAW;
        var logged = base.copy();
        logged.patienceGrowth[0] = 2;
        var changed = List.of(turned, over, logged);
        for (int i = 0; i < parts.size(); i++) {
            for (int j = 0; j < changed.size(); j++) {
                var part = parts.get(i);
                if (i == j) {
                    assertNotEquals(hash(part, base), hash(part, changed.get(j)), "part " + i);
                } else {
                    assertEquals(hash(part, base), hash(part, changed.get(j)), "part " + i + ", change " + j);
                }
            }
        }
    }

    @Test
    void theOrdersAreHashedAsASet() {
        var a = new TurnState();
        a.ordersThisTurn.add(1);
        a.ordersThisTurn.add(2);
        var b = new TurnState();
        b.ordersThisTurn.add(2);
        b.ordersThisTurn.add(1);
        assertEquals(hash(TurnState::hashTurnLog, a), hash(TurnState::hashTurnLog, b));
    }

    private static long hash(BiConsumer<TurnState, Hash64> part, TurnState flow) {
        var h = new Fnv1a64();
        part.accept(flow, h);
        return h.value();
    }
}
