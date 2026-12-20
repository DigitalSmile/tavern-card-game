package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Layer.Ribbon;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RibbonsTest {

    private static final Vec3 COLOUR = new Vec3(2, 1, 0.5f);

    /// Card 1 at the origin, card 2 at x = 4; card 3 moves along x at one unit a second.
    private static final Positions TABLE = (key, time) -> switch (key) {
        case 1 -> Optional.of(Vec3.ZERO);
        case 2 -> Optional.of(new Vec3(4, 0, 0));
        case 3 -> Optional.of(new Vec3((float) time, 0, 0));
        default -> Optional.empty();
    };

    @Test
    void aProjectileFliesFromItsSourceToItsTargetAlongAnArcThenFades() {
        var ribbons = new Ribbons();
        ribbons.add(1, 2, new Ribbon(RibbonKind.PROJECTILE, COLOUR, 0.1f, 0.5f, 0, 1), 0, 1);
        var early = ribbons.at(0.15, TABLE).getFirst();
        assertEquals(Ribbons.POINTS, early.points().size());
        assertEquals(0, early.points().getFirst().x(), 1e-5, "its tail still at the source");
        assertTrue(early.points().getLast().x() > 1, "its head eases out fast: " + early.points().getLast());
        var mid = ribbons.at(0.5, TABLE).getFirst();
        assertTrue(mid.points().get(Ribbons.POINTS / 2).y() > Ribbons.LIFT + 0.2f, "arcing over the table");
        var landed = ribbons.at(1, TABLE).getFirst();
        assertEquals(4, landed.points().getLast().x(), 1e-4, "at its target");
        assertEquals(1, landed.fade(), 1e-6);
        var fading = ribbons.at(1 + Ribbons.FADE / 2, TABLE).getFirst();
        assertTrue(fading.fade() < 0.6f && fading.points().getFirst().x() > landed.points().getFirst().x(), "the tail catches up");
        assertEquals(0, ribbons.at(1 + Ribbons.FADE, TABLE).size(), "gone");
    }

    @Test
    void aTrailFollowsItsCardsOwnPath() {
        var ribbons = new Ribbons();
        ribbons.add(VfxCue.NO_SOURCE, 3, new Ribbon(RibbonKind.TRAIL, COLOUR, 0.1f, 0, 0, 1), 0, 1);
        var trail = ribbons.at(0.5, TABLE).getFirst();
        assertEquals(0.5f, trail.points().getLast().x(), 1e-5, "its head where the card is");
        assertEquals(0.5f - Ribbons.TRAIL, trail.points().getFirst().x(), 1e-5, "its tail where the card was");
    }

    @Test
    void aRibbonWhoseCardsAreGoneIsDropped() {
        var ribbons = new Ribbons();
        ribbons.add(9, 2, new Ribbon(RibbonKind.PROJECTILE, COLOUR, 0.1f, 0.5f, 0, 1), 0, 1);
        assertEquals(0, ribbons.at(0.5, TABLE).size());
    }

    @Test
    void theStripTapersToTheTailAndFacesTheEye() {
        var path = new RibbonPath(List.of(Vec3.ZERO, new Vec3(1, 0, 0), new Vec3(2, 0, 0)), COLOUR, 0.2f, 1);
        var eye = new Vec3(1, 5, 0);
        var floats = RibbonStrip.build(List.of(path), eye);
        assertEquals(2 * RibbonStrip.SEGMENT * RibbonStrip.FLOATS, floats.length);
        // The first vertex is the tail's left: no width, no light.
        assertEquals(0, floats[0], 1e-6);
        assertEquals(0, floats[3], 1e-6);
        // The head's two vertices are a width apart, across the line of sight (along z here).
        float[] headLeft = vertex(floats, 11);
        float[] headRight = vertex(floats, 10);
        assertEquals(0.2f, Math.abs(headLeft[2] - headRight[2]), 1e-5);
        assertEquals(2, headLeft[0], 1e-5);
        assertEquals(2, headLeft[3], 1e-5, "the head at full light");
    }

    private static float[] vertex(float[] floats, int index) {
        var out = new float[RibbonStrip.FLOATS];
        System.arraycopy(floats, index * RibbonStrip.FLOATS, out, 0, RibbonStrip.FLOATS);
        return out;
    }
}
