package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Layer.Decal;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// The marks on the table (ADR 0064; design system 4, "decals: projected quads on the board"): each
/// laid where its card is when it starts, then left there as the card goes; it fades in over
/// [#FADE_IN] seconds and out over the last [#FADE_OUT] share of its life. At most [#MAX], the
/// newest.
public final class Decals {

    /// The marks drawn at once.
    public static final int MAX = 32;
    static final double FADE_IN = 0.06;
    static final double FADE_OUT = 0.4;

    private final List<Playing> decals = new ArrayList<>();
    private int count;

    private static final class Playing {
        final int key;
        final Decal decal;
        final double start;
        final double life;
        final float angle;
        Vec3 centre;

        Playing(int key, Decal decal, double start, double life, float angle) {
            this.key = key;
            this.decal = decal;
            this.start = start;
            this.life = life;
            this.angle = angle;
        }
    }

    /// Lays `decal` under the card with `key` from `start` (plus its own start times `scale`) for its
    /// life times `scale`.
    public void add(int key, Decal decal, double start, double scale) {
        Objects.requireNonNull(decal, "decal");
        // A turn per mark, so two scorches do not look alike.
        float angle = (float) ((++count * 2.399963) % (2 * Math.PI));
        decals.add(new Playing(key, decal, start + decal.at() * scale, decal.life() * scale, angle));
    }

    /// The marks at `now`, the oldest first; ended ones are let go, and one whose card was never
    /// there when it started is dropped.
    public List<DecalMark> at(double now, Positions positions) {
        decals.removeIf(p -> now >= p.start + p.life);
        var out = new ArrayList<DecalMark>();
        for (var it = decals.iterator(); it.hasNext(); ) {
            var p = it.next();
            if (now < p.start) {
                continue;
            }
            if (p.centre == null) {
                var at = positions.of(p.key, p.start);
                if (at.isEmpty()) {
                    it.remove();
                    continue;
                }
                p.centre = new Vec3(at.get().x(), 0, at.get().z());
            }
            double age = now - p.start;
            double in = Math.min(1, age / (FADE_IN * p.life / p.decal.life()));
            double left = 1 - age / p.life;
            double fading = Math.min(1, left / FADE_OUT);
            out.add(new DecalMark(p.decal.kind(), p.centre, p.decal.size(), p.angle, (float) (in * fading), (float) age,
                    p.key));
        }
        return out.size() > MAX ? List.copyOf(out.subList(out.size() - MAX, out.size())) : out;
    }

    public void clear() {
        decals.clear();
    }
}
