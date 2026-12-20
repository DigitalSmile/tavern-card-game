package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.hash.Fnv1a64;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ZonesTest {

    @Test
    void aRowEffectIsKeptWithItsTurnsAndClearedWithoutThem() {
        var zones = new Zones(4);
        zones.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 2);
        assertEquals(Optional.of(RowEffect.FROST), zones.rowEffect(1, Row.RANGED));
        assertEquals(2, zones.rowEffectTurns(1, Row.RANGED));
        assertEquals(Optional.empty(), zones.rowEffect(0, Row.RANGED), "per side");

        zones.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 0);
        assertEquals(Optional.empty(), zones.rowEffect(1, Row.RANGED));
        assertEquals(0, zones.rowEffectTurns(1, Row.RANGED));
    }

    @Test
    void aCopyCopiesEveryListAndRow() {
        // given
        var zones = new Zones(4);
        zones.list(0, Zone.HAND).add(3);
        // when
        var copy = zones.copy();
        copy.list(0, Zone.HAND).add(4);
        copy.setRowEffect(0, Row.MELEE, Optional.of(RowEffect.FOG), 1);
        // then
        assertArrayEquals(new int[]{3}, zones.list(0, Zone.HAND).toArray());
        assertArrayEquals(new int[]{3, 4}, copy.list(0, Zone.HAND).toArray());
        assertEquals(Optional.empty(), zones.rowEffect(0, Row.MELEE));
        assertSame(zones.list(1, Zone.DECK.ordinal()), zones.list(1, Zone.DECK), "by ordinal or by zone");
    }

    @Test
    void rowEffectsAndListsAreHashedApart() {
        var base = new Zones(4);
        var moved = base.copy();
        moved.list(1, Zone.GRAVEYARD).add(0);
        var frosted = base.copy();
        frosted.setRowEffect(0, Row.MELEE, Optional.of(RowEffect.FROST), 3);

        assertNotEquals(lists(base), lists(moved));
        assertEquals(rowEffects(base), rowEffects(moved));
        assertNotEquals(rowEffects(base), rowEffects(frosted));
        assertEquals(lists(base), lists(frosted));
    }

    private static long lists(Zones zones) {
        var h = new Fnv1a64();
        zones.hashLists(h);
        return h.value();
    }

    private static long rowEffects(Zones zones) {
        var h = new Fnv1a64();
        zones.hashRowEffects(h);
        return h.value();
    }
}
