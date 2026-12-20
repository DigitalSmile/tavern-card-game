package io.github.digitalsmile.tavern.render.vfx;

/// What the screen impulses playing add up to at a time (ADR 0067): the post chain's last pass
/// reads it.
///
/// @param vignette  how much darker the corners are than the post chain's own vignette, 0..1
/// @param chromatic how far red and blue are pulled apart at the picture's edge, in screen heights
public record ScreenImpulse(float vignette, float chromatic) {

    /// Nothing playing.
    public static final ScreenImpulse NONE = new ScreenImpulse(0, 0);

    public ScreenImpulse {
        if (!(vignette >= 0 && vignette <= 1) || !(chromatic >= 0)) {
            throw new IllegalArgumentException("vignette " + vignette + ", chromatic " + chromatic);
        }
    }

    /// This impulse without its chromatic part: on a tier that has none.
    public ScreenImpulse withoutChromatic() {
        return chromatic == 0 ? this : new ScreenImpulse(vignette, 0);
    }
}
