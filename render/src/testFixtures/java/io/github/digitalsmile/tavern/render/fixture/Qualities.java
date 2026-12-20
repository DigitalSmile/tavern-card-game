package io.github.digitalsmile.tavern.render.fixture;

import io.github.digitalsmile.tavern.render.quality.Quality;

/// A [Quality] with one feature switched, for tests that compare a picture with and without it.
public final class Qualities {

    private Qualities() {
    }

    /// `quality` with bloom on or off.
    public static Quality bloom(Quality quality, boolean on) {
        return new Quality(quality.tier(), quality.samples(), quality.shadowSize(), on, quality.particles(),
                quality.lights(), quality.distortion(), quality.depthOfField(), quality.chromatic(), quality.videos());
    }

    /// `quality` with the effects' point lights on or off.
    public static Quality lights(Quality quality, boolean on) {
        return new Quality(quality.tier(), quality.samples(), quality.shadowSize(), quality.bloom(), quality.particles(),
                on, quality.distortion(), quality.depthOfField(), quality.chromatic(), quality.videos());
    }

    /// `quality` with the shockwaves on or off.
    public static Quality distortion(Quality quality, boolean on) {
        return new Quality(quality.tier(), quality.samples(), quality.shadowSize(), quality.bloom(), quality.particles(),
                quality.lights(), on, quality.depthOfField(), quality.chromatic(), quality.videos());
    }

    /// `quality` with the chromatic impulses on or off.
    public static Quality chromatic(Quality quality, boolean on) {
        return new Quality(quality.tier(), quality.samples(), quality.shadowSize(), quality.bloom(), quality.particles(),
                quality.lights(), quality.distortion(), quality.depthOfField(), on, quality.videos());
    }
}
