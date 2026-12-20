package io.github.digitalsmile.tavern.sim.calibrate.schedule;

import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.roster.character.NeutralProfile;
import io.github.digitalsmile.tavern.sim.calibrate.Ladder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameCostTest {

    @Test
    void aGameCostsItsIterationsTimesItsDepth() {
        assertEquals(400, GameCost.of(new Budget(400, 1, 0.6)));
        assertEquals(1_600, GameCost.of(new Budget(800, 0, 0.5).withDepth(2)));
        assertEquals(800 * GameCost.DEEPEST, GameCost.of(new Budget(800, 0, 0.5).withDepth(Budget.ROUND)));
    }

    @Test
    void slipsAndBlundersCostTheSameSearch() {
        var search = new Budget(400, 1, 0.6);
        assertEquals(GameCost.of(search), GameCost.of(search.withSlip(0.5).withBlunder(1)));
    }

    @Test
    void theTopOfTheLadderAndTheDeckProfileAreTheDearest() {
        double top = GameCost.of(Ladder.rung(Ladder.RUNGS.size() - 1));
        assertTrue(top > GameCost.of(NeutralProfile.BUDGET));
        assertTrue(GameCost.of(NeutralProfile.BUDGET) > GameCost.of(Ladder.rung(0)));
    }
}
