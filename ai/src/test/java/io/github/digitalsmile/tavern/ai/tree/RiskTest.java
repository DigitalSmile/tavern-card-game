package io.github.digitalsmile.tavern.ai.tree;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The appetite for variance a root choice weighs (ADR 0105).
class RiskTest {

    private static Node node(double... values) {
        var node = new Node(0.5);
        for (double value : values) {
            node.add(value, false);
        }
        return node;
    }

    @Test
    void itStaysInRange() {
        assertEquals(1, new Risk(1).value());
        assertEquals(-1, new Risk(-1).value());
        var thrown = assertThrows(IllegalArgumentException.class, () -> new Risk(1.5));
        assertEquals("risk must be in [-1, 1]: 1.5", thrown.getMessage());
        assertThrows(IllegalArgumentException.class, () -> new Risk(-1.01));
        assertThrows(IllegalArgumentException.class, () -> new Risk(Double.NaN));
    }

    @Test
    void withoutRiskOnlyTheMostVisitedIsInTheRunning() {
        var none = new Risk(0);
        assertTrue(none.considers(40, 40));
        assertFalse(none.considers(39, 40));
        var some = new Risk(-0.3);
        assertTrue(some.considers(20, 40), "within half of the most visits");
        assertFalse(some.considers(19, 40));
    }

    @Test
    void riskWeighsTheSpreadOfValues() {
        var spread = node(0.2, 0.8);
        assertEquals(0.3, spread.spread(), 1e-12);
        assertEquals(0.5, new Risk(0).score(0.5, spread), "the mean alone");
        assertEquals(0.5 + Risk.WEIGHT * 0.3, new Risk(1).score(0.5, spread), 1e-12);
        assertEquals(0.5 - Risk.WEIGHT * 0.5 * 0.3, new Risk(-0.5).score(0.5, spread), 1e-12);
    }
}
