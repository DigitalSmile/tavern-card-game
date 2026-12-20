package io.github.digitalsmile.tavern.render.particle;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.nio.ByteBuffer;
import java.util.Objects;

/// One particle as it is born (ADR 0061): what [Emitter#burst] makes and what a slot of the GPU's
/// particle buffer holds, [#STRIDE] bytes in `particle_sim`'s and `particle.vert`'s layout:
///
/// ```hlsl
/// float4 positionAge;  // xyz, age in seconds (0 at birth, more when born late)
/// float4 velocityLife; // xyz in units a second, life in seconds (0: an empty slot)
/// float4 colourSize;   // rgb, HDR and premultiplied; the size, a side in world units
/// float4 motion;       // the size's growth by the end, drag a second, gravity, opacity
/// float4 shape;        // the stretch along its motion, in seconds of it (ADR 0069); yzw unused
/// ```
///
/// @param position where it starts
/// @param velocity how fast it moves at first, in units a second
/// @param life     how long it lives, in seconds
/// @param size     a side of its quad, in world units
/// @param grow     how much bigger it is at the end of its life
/// @param drag     how much of its speed it loses a second (exponential)
/// @param gravity  how fast it falls, in units a second squared
/// @param colour   its light, HDR and premultiplied
/// @param opacity  how much it hides what is behind it: 0 adds light alone, 1 covers
/// @param stretch  how far its quad is drawn out along its motion, in seconds of it: 0 round, more
///                 a streak (rain, ADR 0069)
/// @param age      how old it is when it reaches the GPU, in seconds: 0 for one born on time, more for
///                 one born late (a burst asked for in the past, the VFX lab's scrub, ADR 0071)
public record Particle(Vec3 position, Vec3 velocity, float life, float size, float grow, float drag, float gravity,
                       Vec3 colour, float opacity, float stretch, float age) {

    /// How high over the table a particle rests, how much of its speed a bounce keeps up and along
    /// the table: `particle_sim`'s constants.
    static final float FLOOR = 0.003f;
    static final float BOUNCE = 0.25f;
    static final float SLIDE = 0.6f;
    /// The step [#aged] moves a particle by.
    static final double AGE_STEP = 1 / 60.0;

    /// The bytes of one particle on the GPU.
    public static final int STRIDE = 80;

    public Particle {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(velocity, "velocity");
        Objects.requireNonNull(colour, "colour");
        if (!(life > 0) || !(size > 0) || !(grow > 0) || drag < 0 || !(opacity >= 0 && opacity <= 1) || !(stretch >= 0) || !(age >= 0)) {
            throw new IllegalArgumentException("life " + life + ", size " + size + ", grow " + grow + ", drag " + drag
                    + ", opacity " + opacity + ", stretch " + stretch + ", age " + age);
        }
    }

    /// A particle born on time.
    public Particle(Vec3 position, Vec3 velocity, float life, float size, float grow, float drag, float gravity,
                    Vec3 colour, float opacity, float stretch) {
        this(position, velocity, life, size, grow, drag, gravity, colour, opacity, stretch, 0);
    }

    /// A round particle born on time.
    public Particle(Vec3 position, Vec3 velocity, float life, float size, float grow, float drag, float gravity,
                    Vec3 colour, float opacity) {
        this(position, velocity, life, size, grow, drag, gravity, colour, opacity, 0);
    }

    /// Whether it is still alive at its age.
    public boolean alive() {
        return age < life;
    }

    /// This particle `seconds` older, moved as `particle_sim` would have moved it in steps of
    /// [#AGE_STEP]: falling by its gravity, slowed by its drag, bouncing off the table.
    public Particle aged(double seconds) {
        if (!(seconds > 0)) {
            return this;
        }
        float x = position.x();
        float y = position.y();
        float z = position.z();
        float vx = velocity.x();
        float vy = velocity.y();
        float vz = velocity.z();
        double left = seconds;
        while (left > 1e-9) {
            float dt = (float) Math.min(AGE_STEP, left);
            vy -= gravity * dt;
            float keep = (float) Math.exp(-drag * dt);
            vx *= keep;
            vy *= keep;
            vz *= keep;
            x += vx * dt;
            y += vy * dt;
            z += vz * dt;
            if (y < FLOOR && vy < 0) {
                y = FLOOR;
                vx *= SLIDE;
                vy = -vy * BOUNCE;
                vz *= SLIDE;
            }
            left -= dt;
        }
        return new Particle(new Vec3(x, y, z), new Vec3(vx, vy, vz), life, size, grow, drag, gravity, colour, opacity,
                stretch, age + (float) seconds);
    }

    /// Writes its [#STRIDE] bytes at `out`'s position, in `out`'s byte order, and moves it on.
    public void put(ByteBuffer out) {
        out.putFloat(position.x()).putFloat(position.y()).putFloat(position.z()).putFloat(age);
        out.putFloat(velocity.x()).putFloat(velocity.y()).putFloat(velocity.z()).putFloat(life);
        out.putFloat(colour.x()).putFloat(colour.y()).putFloat(colour.z()).putFloat(size);
        out.putFloat(grow).putFloat(drag).putFloat(gravity).putFloat(opacity);
        out.putFloat(stretch).putFloat(0).putFloat(0).putFloat(0);
    }
}
