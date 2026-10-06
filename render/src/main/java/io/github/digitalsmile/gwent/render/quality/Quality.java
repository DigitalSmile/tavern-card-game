package io.github.digitalsmile.gwent.render.quality;

import java.util.Objects;

/// The board's render features (ADR 0060): what a [Tier] switches on, each also switched alone
/// (design system 10: "Each feature is also an individual toggle").
///
/// @param tier       the tier the features started from
/// @param samples    samples per pixel of the scene: 1 (no MSAA), 2, 4 or 8 (ADR 0051)
/// @param shadowSize the key light's shadow map, in texels a side (ADR 0052)
/// @param bloom      whether the bright parts of the scene bleed light around them
/// @param particles  how many particles can be alive at once (ADR 0061); fewer than
///                   [#PARTICLES] makes every burst smaller by the same share
/// @param lights     whether the effects' point lights shine (ADR 0064; design system 4: Medium and
///                   High)
/// @param distortion whether the effects' shockwaves bend the picture (ADR 0064; High)
/// @param depthOfField whether the board blurs behind the picker, the inspect view and the browser
///                     (ADR 0067; design system 4: Medium and High, "dim only on Low")
/// @param chromatic  whether heavy impacts and a leader's ability split the picture's colours
///                   (ADR 0067; High)
public record Quality(Tier tier, int samples, int shadowSize, boolean bloom, int particles, boolean lights,
                      boolean distortion, boolean depthOfField, boolean chromatic) {

    /// The shadow map's side on Medium (design system 4).
    public static final int SHADOW_SIZE = 2048;
    /// The particles alive at once on Medium and High: four effects at the design's budget of 2,000
    /// (design system 6.5).
    public static final int PARTICLES = 8192;

    public Quality {
        Objects.requireNonNull(tier, "tier");
        if (samples != 1 && samples != 2 && samples != 4 && samples != 8) {
            throw new IllegalArgumentException(samples + " samples; 1, 2, 4 or 8");
        }
        if (shadowSize < 256 || Integer.bitCount(shadowSize) != 1) {
            throw new IllegalArgumentException("a shadow map of " + shadowSize + "; a power of two from 256");
        }
        if (particles < 64) {
            throw new IllegalArgumentException(particles + " particles; at least 64");
        }
    }

    /// What `tier` switches on: design system 10, without the features still to come (FXAA and blob
    /// shadows on Low). Low's particles are a quarter, it has no point lights and dims the board
    /// without blurring it; only High bends the picture and splits its colours.
    public static Quality of(Tier tier) {
        return switch (tier) {
            case LOW -> new Quality(tier, 1, 1024, false, PARTICLES / 4, false, false, false, false);
            case MEDIUM -> new Quality(tier, 4, SHADOW_SIZE, true, PARTICLES, true, false, true, false);
            case HIGH -> new Quality(tier, 4, 4096, true, PARTICLES, true, true, true, true);
        };
    }

    /// What the tier named `text` switches on: `low`, `medium` or `high`, any case.
    ///
    /// @throws IllegalArgumentException for another word
    public static Quality parse(String text) {
        return of(Tier.parse(text));
    }

    /// Medium, the default.
    public static Quality standard() {
        return of(Tier.MEDIUM);
    }

    /// The share of each burst's particles made: 1 with [#PARTICLES] or more.
    public float particleShare() {
        return Math.min(1f, particles / (float) PARTICLES);
    }

    /// These features with `count` samples per pixel.
    public Quality withSamples(int count) {
        return new Quality(tier, count, shadowSize, bloom, particles, lights, distortion, depthOfField, chromatic);
    }

    /// These features with bloom on or off.
    public Quality withBloom(boolean on) {
        return new Quality(tier, samples, shadowSize, on, particles, lights, distortion, depthOfField, chromatic);
    }

    /// These features with the shockwaves on or off.
    public Quality withDistortion(boolean on) {
        return new Quality(tier, samples, shadowSize, bloom, particles, lights, on, depthOfField, chromatic);
    }

    /// These features with the point lights on or off.
    public Quality withLights(boolean on) {
        return new Quality(tier, samples, shadowSize, bloom, particles, on, distortion, depthOfField, chromatic);
    }

    /// These features with the board's blur behind the panels on or off.
    public Quality withDepthOfField(boolean on) {
        return new Quality(tier, samples, shadowSize, bloom, particles, lights, distortion, on, chromatic);
    }

    /// These features with the chromatic impulses on or off.
    public Quality withChromatic(boolean on) {
        return new Quality(tier, samples, shadowSize, bloom, particles, lights, distortion, depthOfField, on);
    }
}
