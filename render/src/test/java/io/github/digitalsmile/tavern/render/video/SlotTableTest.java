package io.github.digitalsmile.tavern.render.video;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SlotTableTest {

    private static final double F = SlotTable.FADE;
    private static final double O = SlotTable.FADE_OUT;

    @Test
    void aVideoKeepsItsSlotAndFadesInOverItsStill() {
        var table = new SlotTable(2);
        table.update(List.of(7L), 10);
        int slot = table.slotOf(7);

        assertNotEquals(SlotTable.NONE, slot);
        assertEquals(0f, table.amount(7, 10));
        table.update(List.of(9L, 7L), 10 + F / 2);
        assertEquals(slot, table.slotOf(7), "kept");
        assertEquals(0.5f, table.amount(7, 10 + F / 2), 1e-5);
        assertEquals(1f, table.amount(7, 10 + 2 * F));
        assertEquals(7L, table.keyOf(slot));
    }

    @Test
    void aVideoNoLongerGivenPicturesFadesOutAndFreesItsSlot() {
        var table = new SlotTable(1);
        table.update(List.of(7L), 0);
        table.update(Set.of(), 2);

        assertEquals(1f, table.amount(7, 2));
        assertEquals(0.5f, table.amount(7, 2 + O / 2), 1e-5);
        assertEquals(1 - SlotTable.ease(0.25), table.amount(7, 2 + O / 4), 1e-5, "eased: slow out of rest");
        table.update(Set.of(), 2 + O);
        assertEquals(SlotTable.NONE, table.slotOf(7));
        assertEquals(0f, table.amount(7, 2 + O));
    }

    @Test
    void aVideoStoppedHalfWayInFadesOutFromWhereItWas() {
        var table = new SlotTable(1);
        table.update(List.of(7L), 0);
        table.update(Set.of(), F / 2);

        assertEquals(0.5f, table.amount(7, F / 2), 1e-5);
        assertEquals(0.25f, table.amount(7, F / 2 + O / 2), 1e-5, "never brighter than when it stopped");
    }

    @Test
    void aVideoBackWhileFadingOutFadesInFromWhereItWas() {
        var table = new SlotTable(1);
        table.update(List.of(7L), 0);
        table.update(Set.of(), 1);
        double faded = 1 - SlotTable.ease(0.25);
        assertEquals(faded, table.amount(7, 1 + O / 4), 1e-5);
        table.update(List.of(7L), 1 + O / 4);

        assertEquals(0, table.slotOf(7));
        assertEquals(faded, table.amount(7, 1 + O / 4), 1e-5, "no jump");
        assertEquals(1f, table.amount(7, 1 + O / 4 + F), 1e-5);
    }

    @Test
    void aNewVideoTakesTheSlotFadingOutLongestAndWaitsWhenAllAreLive() {
        var table = new SlotTable(2);
        table.update(List.of(1L, 2L), 0);
        table.update(List.of(2L), 1);
        table.update(Set.of(), 1.1);
        table.update(List.of(3L), 1.2);

        int first = table.slotOf(3);
        assertNotEquals(SlotTable.NONE, first);
        assertEquals(SlotTable.NONE, table.slotOf(1), "1 stopped first");
        assertNotEquals(SlotTable.NONE, table.slotOf(2), "2 is still fading");
        table.update(List.of(3L, 4L, 5L), 1.3);
        assertEquals(2, List.of(3L, 4L, 5L).stream().filter(key -> table.slotOf(key) != SlotTable.NONE).count());
        assertEquals(SlotTable.NONE, table.slotOf(5), "no room");
    }

    @Test
    void theEasingAndItsInverseMeet() {
        for (double t = 0; t <= 1; t += 0.125) {
            assertEquals(t, SlotTable.uneased(SlotTable.ease(t)), 1e-9);
        }
    }

    @Test
    void noSlotsShowNothing() {
        var table = new SlotTable(0);
        table.update(List.of(7L), 0);

        assertEquals(SlotTable.NONE, table.slotOf(7));
        assertEquals(0f, table.amount(7, 1));
        assertThrows(IllegalArgumentException.class, () -> new SlotTable(-1));
    }
}
