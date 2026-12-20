package io.github.digitalsmile.tavern.render.sign;

import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TableSignsTest {

    @Test
    void theHigherTotalLeadsAndATieLeadsNobody() {
        var signs = new TableSigns(new SideSigns(20, 1, 1), new SideSigns(13, 0, 1), Optional.of(Side.NEAR), 1,
                Map.of(Lane.PLAYER_MELEE, 14), Map.of(Pile.PLAYER_DECK, 12));
        assertTrue(signs.leading(Side.NEAR));
        assertFalse(signs.leading(Side.FAR));
        var tie = new TableSigns(new SideSigns(5, 0, 1), new SideSigns(5, 0, 1), Optional.empty(), 1, Map.of(), Map.of());
        assertFalse(tie.leading(Side.NEAR) || tie.leading(Side.FAR));
        assertEquals(14, signs.row(Lane.PLAYER_MELEE));
        assertEquals(0, signs.row(Lane.OPPONENT_MELEE), "a row not given shows 0");
        assertEquals(12, signs.pile(Pile.PLAYER_DECK));
        assertEquals(0, signs.pile(Pile.OPPONENT_DECK));
    }

    @Test
    void progressIsClampedAndCrownsCannotBeNegative() {
        assertEquals(1, new TableSigns(SideSigns.EMPTY, SideSigns.EMPTY, Optional.empty(), 3, Map.of(), Map.of()).turning());
        assertEquals(0, new SideSigns(0, 0, -1).ignite());
        assertThrows(IllegalArgumentException.class, () -> new SideSigns(0, -1, 1));
        assertEquals(Side.FAR, Side.NEAR.other());
    }
}
