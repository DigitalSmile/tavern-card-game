package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Layer.Decal;
import io.github.digitalsmile.tavern.render.vfx.Layer.Ripple;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DecalsTest {

    @Test
    void aMarkIsLaidWhereItsCardWasAndStaysAsTheCardGoes() {
        boolean[] there = {true};
        Positions positions = (key, _) -> there[0] && key == 1 ? Optional.of(new Vec3(2, 0.01f, -1)) : Optional.empty();
        var decals = new Decals();
        decals.add(1, new Decal(DecalKind.SCORCH, 1.1f, 0.25, 8), 0, 1);
        assertEquals(0, decals.at(0.2, positions).size(), "not before it starts");
        var first = decals.at(0.25, positions).getFirst();
        assertEquals(new Vec3(2, 0, -1), first.centre(), "on the table under the card");
        assertEquals(0, first.opacity(), 1e-6, "fading in");
        there[0] = false;
        var later = decals.at(2, positions).getFirst();
        assertEquals(new Vec3(2, 0, -1), later.centre(), "left there");
        assertEquals(1, later.opacity(), 1e-6);
        assertEquals(1.75f, later.age(), 1e-5);
        assertTrue(decals.at(7.5, positions).getFirst().opacity() < 0.5f, "fading out at the end of its life");
        assertEquals(0, decals.at(8.25, positions).size());
    }

    @Test
    void aMarkWhoseCardWasNeverThereIsDroppedAndMarksAreTurnedApart() {
        var decals = new Decals();
        decals.add(5, new Decal(DecalKind.DUST_RING, 1, 0, 1), 0, 1);
        assertEquals(0, decals.at(0.5, (_, _) -> Optional.empty()).size());
        decals.add(1, new Decal(DecalKind.DUST_RING, 1, 0, 1), 0, 1);
        decals.add(1, new Decal(DecalKind.DUST_RING, 1, 0, 1), 0, 1);
        var marks = decals.at(0.5, (_, _) -> Optional.of(Vec3.ZERO));
        assertNotEquals(marks.get(0).angle(), marks.get(1).angle());
    }

    @Test
    void aRippleGrowsFromWhereItsCardWasAsItFades() {
        var ripples = new Ripples();
        ripples.add(1, new Ripple(0.02f, 1.2f, 0, 0.4), 0, 1);
        Positions positions = (_, _) -> Optional.of(new Vec3(1, 0, 1));
        var start = ripples.at(0, positions).getFirst();
        assertEquals(0, start.radius(), 1e-6);
        assertEquals(0.02f, start.strength(), 1e-6);
        var half = ripples.at(0.2, positions).getFirst();
        assertEquals(0.9f, half.radius(), 1e-5, "eased out: 1 - 0.5²");
        assertEquals(0.01f, half.strength(), 1e-6);
        assertEquals(new Vec3(1, 0, 1), half.centre());
        assertEquals(0, ripples.at(0.4, positions).size());
    }
}
