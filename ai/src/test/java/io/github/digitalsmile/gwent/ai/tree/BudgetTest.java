package io.github.digitalsmile.gwent.ai.tree;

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
    }

    @Test
    void outOfRangeBudgetsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Budget(0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Budget(10, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Budget(10, 0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Budget(10, 0, 0).capped(Duration.ZERO));
    }
}
