package io.github.digitalsmile.tavern.render.post;

import io.github.digitalsmile.tavern.render.vfx.ScreenImpulse;

/// The post chain's settings (ADR 0060; design system 4), and the uniforms its shaders read.
///
/// @param threshold     how bright a colour's brightest channel must be to bloom
/// @param softKnee      how far below the threshold the bloom fades in, quadratically
/// @param bloomStrength how much of the bloom is added to the scene
/// @param bloomRadius   the up chain's tent filter radius, in texels of the level below
/// @param toneKnee      where the tone curve leaves the identity, below 1
/// @param vignette      how much darker the corners are, 0 to 1
/// @param grain         the grain's amplitude, in output units (1/255 is one step of 8 bits)
/// @param focusDim      how much darker the board is behind a panel, out of focus (ADR 0067)
/// @param focusSpread   how far apart the depth of field's blur taps are, in texels of its half-size
///                      targets, in its first round (the second spreads twice as far)
public record PostParameters(float threshold, float softKnee, float bloomStrength, float bloomRadius, float toneKnee,
                             float vignette, float grain, float focusDim, float focusSpread) {

    public PostParameters {
        if (!(threshold > 0) || !(softKnee >= 0) || softKnee > threshold) {
            throw new IllegalArgumentException("a threshold of " + threshold + " with a knee of " + softKnee);
        }
        if (!(bloomStrength >= 0) || !(bloomRadius > 0)) {
            throw new IllegalArgumentException("bloom strength " + bloomStrength + ", radius " + bloomRadius);
        }
        if (!(toneKnee > 0 && toneKnee < 1)) {
            throw new IllegalArgumentException("a tone knee of " + toneKnee + "; between 0 and 1");
        }
        if (!(vignette >= 0 && vignette <= 1) || !(grain >= 0)) {
            throw new IllegalArgumentException("vignette " + vignette + ", grain " + grain);
        }
        if (!(focusDim >= 0 && focusDim <= 1) || !(focusSpread > 0)) {
            throw new IllegalArgumentException("focus dim " + focusDim + ", spread " + focusSpread);
        }
    }

    /// The look tuned on the blockout board: only the glows (above about 0.8) bloom; the curve bends
    /// above 0.85; a subtle vignette; grain of one and a half 8-bit steps. Behind a panel the board
    /// loses 45% of its light, and the panels' scrims a third of the rest: the design's 60%.
    public static PostParameters standard() {
        return new PostParameters(1.0f, 0.2f, 1.0f, 1.0f, 0.85f, 0.18f, 1.5f / 255, 0.45f, 1.5f);
    }

    /// These settings without a vignette or grain: the plain picture, for tests.
    public PostParameters plain() {
        return new PostParameters(threshold, softKnee, bloomStrength, bloomRadius, toneKnee, 0, 0, focusDim, focusSpread);
    }

    /// The tone curve of `post_final` for one value: the identity up to [#toneKnee], then an
    /// exponential shoulder that meets it with the same slope and approaches 1.
    public float tone(float x) {
        if (x <= toneKnee) {
            return x;
        }
        float shoulder = 1 - toneKnee;
        return toneKnee + shoulder * (1 - (float) Math.exp(-(x - toneKnee) / shoulder));
    }

    /// `rgb` through the tone curve as `post_final` applies it: the brightest channel through
    /// [#tone], the others scaled by the same factor, so the hue stays.
    public float[] tone(float red, float green, float blue) {
        float peak = Math.max(red, Math.max(green, blue));
        float scale = peak > toneKnee ? tone(peak) / peak : 1;
        return new float[]{red * scale, green * scale, blue * scale};
    }

    /// `bloom_down`'s uniforms for a source level of `width` × `height` texels; the first level
    /// thresholds.
    public float[] down(int width, int height, boolean first) {
        return new float[]{1f / width, 1f / height, threshold, softKnee, first ? 1 : 0, 0, 0, 0};
    }

    /// `bloom_up`'s uniforms for a source level of `width` × `height` texels.
    public float[] up(int width, int height) {
        return new float[]{1f / width, 1f / height, bloomRadius, 0};
    }

    /// `post_final`'s uniforms with the board in focus and no impulse playing.
    public float[] last(boolean bloom, double aspect, double seconds) {
        return last(bloom, aspect, seconds, 0, ScreenImpulse.NONE);
    }

    /// `post_final`'s uniforms: with or without the bloom, for a target of `aspect` (width over
    /// height) at `seconds` on the canvas's clock, the board `focus` out of focus (0..1, [FocusFade])
    /// and the screen changed by `impulse` (ADR 0067).
    public float[] last(boolean bloom, double aspect, double seconds, float focus, ScreenImpulse impulse) {
        return new float[]{bloom ? bloomStrength : 0, toneKnee, vignette, grain, (float) aspect, (float) seconds, 0, 0,
                Math.clamp(focus, 0, 1), focusDim, impulse.vignette(), impulse.chromatic()};
    }

    /// `dof_blur`'s uniforms: one pass of the depth of field's blur along (`dx`, `dy`) in texels of a
    /// target of `width` × `height`, `round` 0 or 1 (the second spreads twice as far).
    public float[] blur(int width, int height, int dx, int dy, int round) {
        float spread = focusSpread * (round + 1);
        return new float[]{dx * spread / width, dy * spread / height, 0, 0};
    }
}
