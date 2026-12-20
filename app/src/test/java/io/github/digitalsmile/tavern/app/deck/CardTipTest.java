package io.github.digitalsmile.tavern.app.deck;

import dev.goldberry.render.model.LogicalRect;
import org.junit.jupiter.api.Test;

import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Where a card's description floats (ADR 0192).
class CardTipTest {

    private static final LogicalRect STAGE = LogicalRect.of(18, 18, 1884, 1044);

    @Test
    void aCardWithRoomAtItsRightHasItsTipThereLevelWithItsTop() {
        var place = CardTip.place(LogicalRect.of(100, 100, 160, 270), STAGE);
        assertEquals(OptionalDouble.of(100 + 160 + CardTip.GAP - 18), place.left());
        assertEquals(OptionalDouble.empty(), place.right());
        assertEquals(100 - 18 - CardTip.MARGIN, place.lead(), "from the page's top to the card's");
        assertTrue(place.down());
    }

    @Test
    void aCardAtThePagesRightEdgeHasItsTipAtItsLeftAndInTheLowerHalfStandingOnItsFoot() {
        var card = LogicalRect.of(1700, 700, 160, 270);
        var place = CardTip.place(card, STAGE);
        assertEquals(OptionalDouble.of(STAGE.right() - card.left() + CardTip.GAP), place.right());
        assertEquals(OptionalDouble.empty(), place.left());
        assertEquals(STAGE.bottom() - card.bottom() - CardTip.MARGIN, place.lead(), 1e-3);
        assertFalse(place.down());
    }

    @Test
    void aCardAtThePagesEdgeLeavesNoNegativeLead() {
        assertEquals(0, CardTip.place(LogicalRect.of(100, 18, 160, 270), STAGE).lead());
    }
}
