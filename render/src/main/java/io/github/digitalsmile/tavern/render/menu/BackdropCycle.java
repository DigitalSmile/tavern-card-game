package io.github.digitalsmile.tavern.render.menu;

/// Which backdrops show at a time (ADR 0130): each in turn for [#HOLD] seconds, the next fading in
/// over the last [#FADE] of them, round and round; each zooming in slowly from the moment it begins
/// to fade in until it has faded out, drifting to one side, the next to the other.
public final class BackdropCycle {

    /// How long a backdrop shows, its fade into the next included, in seconds.
    public static final double HOLD = 24;
    /// How long the next takes to fade in.
    public static final double FADE = 3.5;
    /// How far a backdrop zooms in over its whole time on the screen.
    public static final double ZOOM = 0.07;
    /// How long the backdrop takes to come out of black when it first shows.
    public static final double INTRO = 1.5;

    private BackdropCycle() {
    }

    /// What shows at `seconds` of `count` backdrops.
    ///
    /// @param current the one showing
    /// @param next    the one fading in (the current one when there is one backdrop)
    /// @param blend   how far `next` has faded in, 0 to 1
    /// @param zoom    the current one's zoom, from 1
    /// @param nextZoom the next one's zoom, from 1
    /// @param side    the current one's drift: -1 or 1
    /// @param intro   how far the whole has come out of black, 0 to 1
    public record Phase(int current, int next, float blend, float zoom, float nextZoom, float side, float intro) {
    }

    public static Phase at(double seconds, int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("no backdrops");
        }
        double time = Math.max(0, seconds);
        long turn = (long) Math.floor(time / HOLD);
        double into = time - turn * HOLD;
        int current = (int) (turn % count);
        int next = (int) ((turn + 1) % count);
        double fadeFrom = HOLD - FADE;
        double blend = count == 1 ? 0 : Math.clamp((into - fadeFrom) / FADE, 0, 1);
        // A backdrop is on the screen from its fade in to the end of its fade out: HOLD + FADE.
        double span = HOLD + FADE;
        double zoom = 1 + ZOOM * Math.clamp((into + FADE) / span, 0, 1);
        double nextZoom = 1 + ZOOM * Math.clamp((into - fadeFrom) / span, 0, 1);
        float side = turn % 2 == 0 ? 1 : -1;
        return new Phase(current, next, (float) blend, (float) zoom, (float) nextZoom, side,
                (float) Math.clamp(time / INTRO, 0, 1));
    }
}
