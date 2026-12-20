package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Layer.Track;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/// The card-surface tracks playing on the scene's cards (ADR 0063), by card key, and what they add
/// up to at a time ([#at]).
///
/// Each track runs from its start for its duration on the scene's clock. A dissolve holds the card
/// burned away after it ends, until the card leaves the scene ([#retain]); every other track is
/// let go once it ends.
public final class SurfaceTracks {

    /// How many times a jolt swings to and fro over its duration.
    static final double JOLT_SWINGS = 3;

    private final Map<Integer, List<Playing>> tracks = new HashMap<>();

    /// A track on its card, from `start` for `duration` seconds of the scene's clock.
    private record Playing(Track track, double start, double duration) {

        double t(double now) {
            return Math.clamp((now - start) / duration, 0, 1);
        }
    }

    /// Plays `track` on the card with `key`, its own start `scale` times its time after `start`, and
    /// as long as its duration times `scale` (a speed setting's 1 / speed).
    public void add(int key, Track track, double start, double scale) {
        Objects.requireNonNull(track, "track");
        tracks.computeIfAbsent(key, _ -> new ArrayList<>())
                .add(new Playing(track, start + track.at() * scale, track.duration() * scale));
    }

    /// What the tracks on the card with `key` add up to at `now`; ended tracks other than a
    /// dissolve are let go.
    public CardSurface at(int key, double now) {
        var playing = tracks.get(key);
        if (playing == null) {
            return CardSurface.NONE;
        }
        playing.removeIf(p -> p.track().kind() != SurfaceKind.DISSOLVE && now >= p.start() + p.duration());
        if (playing.isEmpty()) {
            tracks.remove(key);
            return CardSurface.NONE;
        }
        float flash = 0;
        float glow = 0;
        float dissolve = 0;
        float sweep = -1;
        var jolt = Vec3.ZERO;
        var colour = Vec3.ZERO;
        float weight = 0;
        for (var p : playing) {
            if (now < p.start()) {
                continue;
            }
            float t = (float) p.t(now);
            var track = p.track();
            float strength = track.strength();
            float w = 0;
            switch (track.kind()) {
                case FLASH -> {
                    float amount = (1 - t) * (1 - t) * Math.min(1, strength);
                    flash = Math.max(flash, amount);
                    w = amount;
                }
                case GLOW -> {
                    float amount = (float) Math.sin(Math.PI * t) * Math.min(1, strength);
                    glow = Math.max(glow, amount);
                    w = amount;
                }
                case DISSOLVE -> {
                    dissolve = Math.max(dissolve, t);
                    w = t < 1 ? 1 : 0;
                }
                case MATERIALIZE -> {
                    dissolve = Math.max(dissolve, 1 - t);
                    w = t < 1 ? 1 : 0;
                }
                case SWEEP -> {
                    sweep = Math.max(sweep, t);
                    w = t < 1 ? 1 : 0;
                }
                case JOLT -> {
                    double swing = Math.sin(2 * Math.PI * JOLT_SWINGS * t) * (1 - t) * strength;
                    jolt = jolt.plus(new Vec3((float) swing, 0, (float) (swing * 0.4)));
                }
            }
            if (w > 0) {
                colour = colour.plus(track.colour().times(w));
                weight += w;
            }
        }
        return new CardSurface(weight > 0 ? colour.times(1 / weight) : Vec3.ZERO, flash, glow, dissolve, sweep, jolt);
    }

    /// Lets go of the tracks of every card but `keys`: the cards that left the scene.
    public void retain(Set<Integer> keys) {
        tracks.keySet().retainAll(keys);
    }

    /// Lets go of every track.
    public void clear() {
        tracks.clear();
    }
}
