package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Layer.Track;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SurfaceTracksTest {

    private static final Vec3 RED = new Vec3(2, 0, 0);
    private static final Vec3 BLUE = new Vec3(0, 0, 2);

    @Test
    void aFlashFadesFromFullToNothingAndIsLetGo() {
        var tracks = new SurfaceTracks();
        tracks.add(1, new Track(SurfaceKind.FLASH, RED, 1, 0, 0.2), 10, 1);
        assertEquals(CardSurface.NONE, tracks.at(1, 9.9), "nothing before it starts");
        assertEquals(1, tracks.at(1, 10).flash(), 1e-6);
        assertEquals(0.25, tracks.at(1, 10.1).flash(), 1e-5, "(1 - t)² halfway");
        assertEquals(RED, tracks.at(1, 10.1).colour());
        assertEquals(CardSurface.NONE, tracks.at(1, 10.2));
        assertEquals(CardSurface.NONE, tracks.at(2, 10.1), "another card");
    }

    @Test
    void aDissolveHoldsTheCardGoneUntilItLeavesTheScene() {
        var tracks = new SurfaceTracks();
        tracks.add(1, new Track(SurfaceKind.DISSOLVE, RED, 1, 0.1, 0.4), 0, 1);
        assertEquals(0, tracks.at(1, 0.05).dissolve(), "the pause before it");
        assertEquals(0.5, tracks.at(1, 0.3).dissolve(), 1e-5);
        assertEquals(1, tracks.at(1, 5).dissolve(), "still gone long after");
        tracks.retain(Set.of(2));
        assertEquals(CardSurface.NONE, tracks.at(1, 5), "let go once the card left");
    }

    @Test
    void aMaterializeFormsTheCardAndASweepRisesUpIt() {
        var tracks = new SurfaceTracks();
        tracks.add(1, new Track(SurfaceKind.MATERIALIZE, BLUE, 1, 0, 0.4), 0, 1);
        tracks.add(2, new Track(SurfaceKind.SWEEP, BLUE, 1, 0, 0.4), 0, 1);
        assertEquals(1, tracks.at(1, 0).dissolve(), "all gone at first");
        assertEquals(0.25, tracks.at(1, 0.3).dissolve(), 1e-5);
        assertEquals(-1, tracks.at(1, 0.3).sweep(), "no sweep on it");
        assertEquals(0.75, tracks.at(2, 0.3).sweep(), 1e-5);
        assertEquals(CardSurface.NONE, tracks.at(1, 0.5), "formed and let go");
    }

    @Test
    void aJoltSwingsAndComesToRest() {
        var tracks = new SurfaceTracks();
        tracks.add(1, new Track(SurfaceKind.JOLT, RED, 0.03f, 0, 0.16), 0, 1);
        float most = 0;
        for (double t = 0; t < 0.16; t += 0.005) {
            var jolt = tracks.at(1, t).jolt();
            most = Math.max(most, Math.abs(jolt.x()));
            assertTrue(Math.abs(jolt.x()) <= 0.03f + 1e-6, "within its reach");
        }
        assertTrue(most > 0.01f, "it swings: " + most);
        assertEquals(Vec3.ZERO, tracks.at(1, 0.2).jolt());
    }

    @Test
    void theSpeedSettingScalesWhenAndHowLong() {
        var tracks = new SurfaceTracks();
        tracks.add(1, new Track(SurfaceKind.FLASH, RED, 1, 0.2, 0.2), 0, 0.5);
        assertEquals(CardSurface.NONE, tracks.at(1, 0.09));
        assertEquals(1, tracks.at(1, 0.1).flash(), 1e-6, "at ×2 its start comes at 0.1");
        assertEquals(CardSurface.NONE, tracks.at(1, 0.2), "and it lasts 0.1");
    }

    @Test
    void tracksAtOnceMixTheirLight() {
        var tracks = new SurfaceTracks();
        tracks.add(1, new Track(SurfaceKind.FLASH, RED, 1, 0, 1), 0, 1);
        tracks.add(1, new Track(SurfaceKind.SWEEP, BLUE, 1, 0, 1), 0, 1);
        var surface = tracks.at(1, 0);
        assertEquals(new Vec3(1, 0, 1), surface.colour(), "the flash's full weight and the sweep's");
        assertEquals(1, surface.flash());
        assertEquals(0, surface.sweep());
    }
}
