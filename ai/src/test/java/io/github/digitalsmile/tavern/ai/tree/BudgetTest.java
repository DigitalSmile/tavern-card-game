package io.github.digitalsmile.tavern.ai.tree;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BudgetTest {

    @Test
    void aBudgetCountsIterationsUnlessCapped() {
        var budget = new Budget(150, 3, 0.9);
        assertEquals(Optional.empty(), budget.timeCap());
        assertEquals(Optional.of(Duration.ofMillis(1500)), budget.capped(Duration.ofMillis(1500)).timeCap());
        assertEquals(new Budget(600, 3, 0.9), budget.withIterations(600));
        assertEquals(0, budget.slip(), "no slip by default");
        assertEquals(0.3, budget.withSlip(0.3).slip());
        assertEquals(0, budget.blunder(), "no blunder by default");
        assertEquals(0.4, budget.withSlip(0.3).withBlunder(0.4).blunder());
        assertEquals(0.3, budget.withSlip(0.3).withBlunder(0.4).slip(), "a blunder keeps the slip");
        assertEquals(Budget.ROUND, budget.withDepth(Budget.ROUND).depth());
    }

    @Test
    void outOfRangeBudgetsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Budget(0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Budget(10, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Budget(10, 0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Budget(10, 0, 0).capped(Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new Budget(10, 0, 0).withSlip(1.5));
        assertThrows(IllegalArgumentException.class, () -> new Budget(10, 0, 0).withBlunder(-0.1));
        assertThrows(IllegalArgumentException.class, () -> new Budget(10, 0, 0).withDepth(0));
    }
}
