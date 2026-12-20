package io.github.digitalsmile.tavern.render.particle;

import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParticleFieldTest {

    private static List<Particle> particles(int count, float life) {
        var out = new ArrayList<Particle>();
        for (int i = 0; i < count; i++) {
            out.add(new Particle(new Vec3(i, 0, 0), Vec3.UP, life, 0.1f, 1, 0, 0, new Vec3(1, 1, 1), 0));
        }
        return out;
    }

    @Test
    void particlesTakeTheNextSlotsAndWrapAround() {
        var field = new ParticleField(10);
        var first = field.spawn(particles(6, 1));
        assertEquals(1, first.size());
        assertEquals(0, first.getFirst().first());
        assertEquals(6, first.getFirst().count());
        var wrapped = field.spawn(particles(6, 1));
        assertEquals(2, wrapped.size(), "slots 6 to 9, then 0 and 1");
        assertEquals(6, wrapped.get(0).first());
        assertEquals(4, wrapped.get(0).count());
        assertEquals(0, wrapped.get(1).first());
        assertEquals(2, wrapped.get(1).count());
        assertEquals(ByteOrder.LITTLE_ENDIAN, wrapped.get(1).data().order());
        assertEquals(4f, wrapped.get(1).data().getFloat(0), "the fifth particle of the burst, at x = 4");
    }

    @Test
    void moreParticlesThanSlotsKeepTheLast() {
        var field = new ParticleField(4);
        var runs = field.spawn(particles(7, 1));
        assertEquals(4, runs.stream().mapToInt(ParticleField.Run::count).sum());
        assertEquals(3f, runs.getFirst().data().getFloat(0), "the burst's fourth particle first");
    }

    @Test
    void theStepIsTheClocksBetweenFramesCapped() {
        var field = new ParticleField(4);
        assertEquals(0, field.step(10));
        assertEquals(0.016, field.step(10.016), 1e-9);
        assertEquals(ParticleField.MAX_STEP, field.step(11), "a late frame");
        assertEquals(0, field.step(10.5), "never backwards");
    }

    @Test
    void theFieldIsQuietOnceTheLastParticleHasLivedItsLife() {
        var field = new ParticleField(8);
        field.step(0);
        assertFalse(field.alive(), "nothing born yet");
        field.spawn(particles(2, 0.1f));
        assertTrue(field.alive());
        field.step(0.05);
        field.step(0.09);
        assertTrue(field.alive());
        field.step(0.12);
        assertFalse(field.alive(), "0.12 s simulated, past the life of 0.1 s");
    }

    @Test
    void aParticleIsSixteenFloatsInTheShadersOrder() {
        var field = new ParticleField(1);
        var data = field.spawn(List.of(new Particle(new Vec3(1, 2, 3), new Vec3(4, 5, 6), 7, 8, 9, 10, 11,
                new Vec3(12, 13, 14), 0.5f))).getFirst().data();
        assertEquals(Particle.STRIDE, data.remaining());
        float[] expected = {1, 2, 3, 0, 4, 5, 6, 7, 12, 13, 14, 8, 9, 10, 11, 0.5f};
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], data.getFloat(i * 4), "float " + i);
        }
    }
}
