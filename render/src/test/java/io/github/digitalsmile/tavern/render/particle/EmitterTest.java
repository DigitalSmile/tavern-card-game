package io.github.digitalsmile.tavern.render.particle;

import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmitterTest {

    private static final Vec3 ORIGIN = new Vec3(1, 0, -2);

    private static Emitter emitter(EmitterShape shape) {
        return new Emitter(shape, 2, 1, 200, Range.of(0.5f, 1), Range.of(1, 2), Range.of(0.5f), 0, 1, 0.5f,
                Range.of(0.1f), 2, new Vec3(1, 0.5f, 0.2f), 0.3f);
    }

    @Test
    void aStretchGoesOnToEveryParticleAndIntoItsLastFloats() {
        var round = emitter(EmitterShape.POINT);
        assertEquals(0, round.stretch(), "round unless asked");
        var streaks = new Emitter(EmitterShape.POINT, 0, 0, 3, Range.of(1), Range.of(0), Range.of(-4), 0, 0, 0,
                Range.of(0.01f), 1, new Vec3(1, 1, 1), 0, 0.05f);
        var particles = streaks.withCount(5).burst(ORIGIN, 3, 1);
        assertEquals(5, particles.size());
        particles.forEach(particle -> assertEquals(0.05f, particle.stretch()));
        var out = ByteBuffer.allocate(Particle.STRIDE).order(ByteOrder.LITTLE_ENDIAN);
        particles.getFirst().put(out);
        assertEquals(Particle.STRIDE, out.position(), "80 bytes");
        assertEquals(0.05f, out.getFloat(64));
        assertThrows(IllegalArgumentException.class, () -> new Emitter(EmitterShape.POINT, 0, 0, 3, Range.of(1),
                Range.of(0), Range.of(0), 0, 0, 0, Range.of(0.01f), 1, new Vec3(1, 1, 1), 0, -1));
    }

    @Test
    void aParticleBornLateIsAsOldAndAsFarAsItWouldBe() {
        var thrown = new Particle(new Vec3(0, 1, 0), new Vec3(1, 2, 0), 2, 0.1f, 1, 0, 3, new Vec3(1, 1, 1), 0);
        var aged = thrown.aged(0.5);
        assertEquals(0.5f, aged.age(), 1e-6);
        assertEquals(0.5f, aged.position().x(), 1e-4, "no drag: half a unit across");
        assertEquals(1 + 2 * 0.5 - 0.5 * 3 * 0.25, aged.position().y(), 0.03, "under its gravity");
        assertEquals(2 - 3 * 0.5f, aged.velocity().y(), 1e-4);
        assertTrue(aged.alive());
        // It reaches the table at about 1.72 s: 1 + 2t - 1.5t² = 0.
        var bounced = thrown.aged(1.9);
        assertTrue(bounced.position().y() >= Particle.FLOOR - 1e-6, "it bounces off the table");
        assertTrue(Math.abs(bounced.velocity().x()) < 1, "and slides slower");
        assertTrue(!thrown.aged(2.5).alive(), "dead past its life");
        assertEquals(thrown, thrown.aged(0), "on time");
        var out = ByteBuffer.allocate(Particle.STRIDE).order(ByteOrder.LITTLE_ENDIAN);
        aged.put(out);
        assertEquals(0.5f, out.getFloat(12), "its age is the first row's w");
    }

    @Test
    void theSameSeedMakesTheSameBurst() {
        var emitter = emitter(EmitterShape.RING);
        assertEquals(emitter.burst(ORIGIN, 7, 1), emitter.burst(ORIGIN, 7, 1));
        assertNotEquals(emitter.burst(ORIGIN, 7, 1), emitter.burst(ORIGIN, 8, 1));
    }

    @Test
    void aQualitysShareMakesFewerButNeverNone() {
        var emitter = emitter(EmitterShape.POINT);
        assertEquals(200, emitter.burst(ORIGIN, 1, 1).size());
        assertEquals(50, emitter.burst(ORIGIN, 1, 0.25f).size());
        assertEquals(1, emitter.withCount(1).burst(ORIGIN, 1, 0.25f).size());
        assertThrows(IllegalArgumentException.class, () -> emitter.burst(ORIGIN, 1, 0));
    }

    @Test
    void eachShapePutsItsParticlesWhereItSays() {
        for (var p : emitter(EmitterShape.RING).burst(ORIGIN, 3, 1)) {
            var d = p.position().minus(ORIGIN);
            assertEquals(1, d.x() * d.x() + 4 * d.z() * d.z(), 1e-4, "on the ellipse 2 × 1: " + d);
        }
        for (var p : emitter(EmitterShape.DISC).burst(ORIGIN, 3, 1)) {
            var d = p.position().minus(ORIGIN);
            assertTrue(d.x() * d.x() + 4 * d.z() * d.z() <= 1 + 1e-4, "inside the ellipse: " + d);
        }
        for (var p : emitter(EmitterShape.FRAME).burst(ORIGIN, 3, 1)) {
            var d = p.position().minus(ORIGIN);
            boolean onEdge = Math.abs(Math.abs(d.x()) - 1) < 1e-4 || Math.abs(Math.abs(d.z()) - 0.5f) < 1e-4;
            assertTrue(onEdge && Math.abs(d.x()) <= 1 + 1e-4 && Math.abs(d.z()) <= 0.5f + 1e-4, "on the rectangle: " + d);
        }
        for (var p : emitter(EmitterShape.POINT).burst(ORIGIN, 3, 1)) {
            assertEquals(ORIGIN, p.position());
        }
    }

    @Test
    void particlesMoveOutwardAndUpAsTheRangesSay() {
        for (var p : emitter(EmitterShape.RING).burst(ORIGIN, 5, 1)) {
            var out = p.position().minus(ORIGIN);
            var flat = new Vec3(p.velocity().x(), 0, p.velocity().z());
            assertTrue(flat.dot(out) > 0, "outward");
            assertTrue(flat.length() >= 1 - 1e-4 && flat.length() <= 2 + 1e-4, "at the radial speed: " + flat.length());
            assertEquals(0.5f, p.velocity().y(), 1e-6, "rising at 0.5 without jitter");
            assertTrue(p.life() >= 0.5f && p.life() <= 1);
            assertEquals(0.3f, p.opacity());
        }
    }

    @Test
    void badEmittersAreRefused() {
        var life = Range.of(1);
        var size = Range.of(0.1f);
        var colour = new Vec3(1, 1, 1);
        assertThrows(IllegalArgumentException.class, () -> new Emitter(EmitterShape.POINT, 0, 0, 0, life, life, life, 0,
                0, 0, size, 1, colour, 0));
        assertThrows(IllegalArgumentException.class, () -> new Emitter(EmitterShape.POINT, 0, 0, 1, Range.of(0), life,
                life, 0, 0, 0, size, 1, colour, 0));
        assertThrows(IllegalArgumentException.class, () -> new Emitter(EmitterShape.POINT, 0, 0, 1, life, life, life, 0,
                0, 0, size, 1, colour, 2));
        assertThrows(IllegalArgumentException.class, () -> Range.of(2, 1));
    }

    @Test
    void goldCardsKickUpMoreDust() {
        assertTrue(Bursts.deployDust(true).count() > Bursts.deployDust(false).count());
        assertEquals(EmitterShape.FRAME, Bursts.deployDust(false).shape(), "from under the card's edges");
    }
}
