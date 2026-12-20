package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.nio.ByteBuffer;
import java.util.Objects;

/// What the effects playing do to one card's surface now (ADR 0063; design system 5, `card_surface`'s
/// per-instance parameters): the card shader's inputs 9 and 10, and an offset of its pose.
///
/// @param colour   the light of the tracks playing, HDR: the flash's, the dissolve's edge, the sweep's
/// @param flash    0..1: a rim and wash of `colour`
/// @param glow     0..1: the whole card lit by `colour`
/// @param dissolve 0..1: how much of the card has burned away
/// @param sweep    0..1: how far up the card a band of `colour` has come; negative for none
/// @param jolt     how far the card is shaken off its pose, world units
/// @param frost    0..1: the rime a frosted row lays on it (ADR 0069; design system 5, `frost`)
public record CardSurface(Vec3 colour, float flash, float glow, float dissolve, float sweep, Vec3 jolt, float frost) {

    /// Nothing playing.
    public static final CardSurface NONE = new CardSurface(Vec3.ZERO, 0, 0, 0, -1, Vec3.ZERO);
    /// The bytes [#put] writes.
    public static final int BYTES = 32;

    public CardSurface {
        Objects.requireNonNull(colour, "colour");
        Objects.requireNonNull(jolt, "jolt");
        if (!(frost >= 0 && frost <= 1)) {
            throw new IllegalArgumentException("frost " + frost);
        }
    }

    /// The effects' surface without frost.
    public CardSurface(Vec3 colour, float flash, float glow, float dissolve, float sweep, Vec3 jolt) {
        this(colour, flash, glow, dissolve, sweep, jolt, 0);
    }

    /// This surface under `value` of frost.
    public CardSurface withFrost(float value) {
        return value == frost ? this : new CardSurface(colour, flash, glow, dissolve, sweep, jolt, value);
    }

    /// Writes `(r, g, b, flash)` and `(dissolve, sweep, glow, frost)` at `out`'s position.
    public void put(ByteBuffer out) {
        out.putFloat(colour.x()).putFloat(colour.y()).putFloat(colour.z()).putFloat(flash);
        out.putFloat(dissolve).putFloat(sweep).putFloat(glow).putFloat(frost);
    }
}
