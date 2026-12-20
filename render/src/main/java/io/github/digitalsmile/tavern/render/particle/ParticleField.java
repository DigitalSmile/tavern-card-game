package io.github.digitalsmile.tavern.render.particle;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/// The CPU's side of the GPU particle buffer (ADR 0061): which slot the next particle is born in,
/// how far the simulation steps each frame, and until when anything can be alive. Its time is the
/// simulation's: the sum of the steps, which falls behind the scene's clock when frames come late.
///
/// The buffer is a ring of [#capacity] slots. New particles take the next slots, the oldest are
/// overwritten when it wraps; [#spawn] gives the bytes to upload, one run per contiguous stretch.
/// The GPU ages and moves them; a slot whose particle has died stays empty until it is reused.
public final class ParticleField {

    /// The longest step the simulation takes in one frame, in seconds: a frame that comes late does
    /// not throw the particles across the board.
    public static final double MAX_STEP = 1 / 20.0;

    private final int capacity;
    private int next;
    private double last = Double.NaN;
    private double simulated;
    private double quietAt = Double.NEGATIVE_INFINITY;

    /// Bytes to upload into the buffer from slot `first`.
    ///
    /// @param first the first slot
    /// @param data  [Particle#STRIDE] bytes per slot, little-endian, ready to read
    public record Run(int first, ByteBuffer data) {

        /// How many slots it fills.
        public int count() {
            return data.remaining() / Particle.STRIDE;
        }
    }

    /// @param capacity how many particles can be alive at once
    public ParticleField(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("a capacity of " + capacity);
        }
        this.capacity = capacity;
    }

    public int capacity() {
        return capacity;
    }

    /// Takes the next slots for `particles`, born now: the runs to upload, in slot order of writing.
    /// More particles than slots keep the last [#capacity].
    public List<Run> spawn(List<Particle> particles) {
        if (particles.isEmpty()) {
            return List.of();
        }
        var born = particles.size() > capacity ? particles.subList(particles.size() - capacity, particles.size())
                : particles;
        for (var particle : born) {
            quietAt = Math.max(quietAt, simulated + particle.life());
        }
        var runs = new ArrayList<Run>(2);
        int at = 0;
        while (at < born.size()) {
            int count = Math.min(born.size() - at, capacity - next);
            var data = ByteBuffer.allocate(count * Particle.STRIDE).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < count; i++) {
                born.get(at + i).put(data);
            }
            runs.add(new Run(next, data.flip()));
            at += count;
            next = (next + count) % capacity;
        }
        return runs;
    }

    /// The simulation's step to `now`, a time of the scene's clock, from the last call: 0 the first
    /// time, never negative, at most [#MAX_STEP].
    public double step(double now) {
        double step = Double.isNaN(last) ? 0 : Math.clamp(now - last, 0, MAX_STEP);
        last = Double.isNaN(last) ? now : Math.max(last, now);
        simulated += step;
        return step;
    }

    /// Whether a particle may still be alive: the simulation and the draw are skipped once the last
    /// one born has died.
    public boolean alive() {
        return simulated < quietAt;
    }
}
