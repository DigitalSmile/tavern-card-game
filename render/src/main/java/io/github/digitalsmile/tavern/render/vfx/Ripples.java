package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Layer.Ripple;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/// The effects' shockwaves (ADR 0064): each centred where its card is when it starts, its ring easing
/// out to its radius as its strength fades. At most [#MAX] at once, the strongest; design system 6.5
/// allows one distortion layer per effect.
public final class Ripples {

    /// The waves the distortion pass takes.
    public static final int MAX = 4;

    private final List<Playing> ripples = new ArrayList<>();

    private static final class Playing {
        final int key;
        final Ripple ripple;
        final double start;
        final double duration;
        Vec3 centre;

        Playing(int key, Ripple ripple, double start, double duration) {
            this.key = key;
            this.ripple = ripple;
            this.start = start;
            this.duration = duration;
        }
    }

    /// Sends `ripple` out from the card with `key` from `start` (plus its own start times `scale`)
    /// for its duration times `scale`.
    public void add(int key, Ripple ripple, double start, double scale) {
        Objects.requireNonNull(ripple, "ripple");
        ripples.add(new Playing(key, ripple, start + ripple.at() * scale, ripple.duration() * scale));
    }

    /// The waves at `now`, the strongest first, at most [#MAX].
    public List<Wave> at(double now, Positions positions) {
        ripples.removeIf(p -> now >= p.start + p.duration);
        var out = new ArrayList<Wave>();
        for (var it = ripples.iterator(); it.hasNext(); ) {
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
                p.centre = at.get();
            }
            double t = (now - p.start) / p.duration;
            float grown = (float) (1 - (1 - t) * (1 - t));
            out.add(new Wave(p.centre, p.ripple.radius() * grown, p.ripple.strength() * (float) (1 - t)));
        }
        out.sort(Comparator.comparingDouble(Wave::strength).reversed());
        return out.size() > MAX ? List.copyOf(out.subList(0, MAX)) : out;
    }

    public void clear() {
        ripples.clear();
    }
}
