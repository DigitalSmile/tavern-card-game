package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.ai.tree.Budget;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BudgetSpecTest {

    @Test
    void aFieldLeftOutIsTheDefaults() {
        assertEquals(new Budget(1_500, 0, 0.4).withDepth(2), BudgetSpec.parse("i1500,d2,p0.4"));
        assertEquals(Budget.DEFAULT, BudgetSpec.parse("i800"));
        assertEquals(Budget.ROUND, BudgetSpec.parse("dr").depth());
    }

    @Test
    void everyFieldReadsAndWritesBack() {
        var budget = BudgetSpec.parse("i400, n1.5, p0.6, d3, s0.25, b0.5");
        assertEquals(new Budget(400, 1.5, 0.6, 3, 0.25, 0.5, budget.timeCap()), budget);
        assertEquals("i400,n1.5,p0.6,d3,s0.25,b0.5", BudgetSpec.format(budget));
        for (var rung : Ladder.RUNGS) {
            assertEquals(rung.budget(), BudgetSpec.parse(BudgetSpec.format(rung.budget())));
        }
    }

    @Test
    void aBrokenSpecIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> BudgetSpec.parse("x3"));
        assertThrows(IllegalArgumentException.class, () -> BudgetSpec.parse("i"));
        assertThrows(IllegalArgumentException.class, () -> BudgetSpec.parse("ifour"));
        assertThrows(IllegalArgumentException.class, () -> BudgetSpec.parse("s2"));
    }
}
