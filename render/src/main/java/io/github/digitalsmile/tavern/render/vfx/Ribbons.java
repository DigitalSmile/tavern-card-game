package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Layer.Ribbon;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The effects' ribbons (ADR 0064; design system 4, "ribbons and trails: projectiles, summon trails"):
/// where each runs at a time, as a [RibbonPath] of [#POINTS] points.
///
/// - A projectile flies from where its source is when it starts to where its target is, along an
///   arc: its head eases out from 0 to 1 over its duration, its tail [#LENGTH] behind; then its tail
///   catches up over [#FADE] seconds as it dims.
/// - A trail follows its target's own path over the last [#TRAIL] seconds of its clip, so it bends
///   as the card's flight does; when the clip ends, it shrinks to the card over [#FADE] seconds.
public final class Ribbons {

    /// How long a ribbon takes to go after its flight, in seconds.
    public static final double FADE = 0.12;
    /// How far behind its head a projectile's tail is, as a share of the flight.
    static final float LENGTH = 0.4f;
    /// How far back in time a trail reaches, in seconds.
    static final double TRAIL = 0.16;
    /// How many points a path has.
    static final int POINTS = 16;
    /// How high over the card's centre a ribbon runs.
    static final float LIFT = 0.08f;

    private final List<Playing> ribbons = new ArrayList<>();

    private record Playing(int source, int target, Ribbon ribbon, double start, double duration) {
    }

    /// Runs `ribbon` from the card `source` (for a projectile) to or behind `target` from `start` (plus
    /// its own start times `scale`) for its duration times `scale`.
    public void add(int source, int target, Ribbon ribbon, double start, double scale) {
        Objects.requireNonNull(ribbon, "ribbon");
        ribbons.add(new Playing(source, target, ribbon, start + ribbon.at() * scale, ribbon.duration() * scale));
    }

    /// The ribbons at `now`; ended ones are let go, and one whose cards are gone is dropped.
    public List<RibbonPath> at(double now, Positions positions) {
        ribbons.removeIf(p -> now >= p.start() + p.duration() + FADE);
        var out = new ArrayList<RibbonPath>();
        for (var p : ribbons) {
            if (now < p.start()) {
                continue;
            }
            var path = switch (p.ribbon().kind()) {
                case PROJECTILE -> projectile(p, now, positions);
                case TRAIL -> trail(p, now, positions);
            };
            path.ifPresent(out::add);
        }
        return out;
    }

    public void clear() {
        ribbons.clear();
    }

    private static Optional<RibbonPath> projectile(Playing p, double now, Positions positions) {
        var from = positions.of(p.source(), p.start());
        var to = positions.of(p.target(), now);
        if (from.isEmpty() || to.isEmpty()) {
            return Optional.empty();
        }
        double t = (now - p.start()) / p.duration();
        float head = t >= 1 ? 1 : (float) (1 - (1 - t) * (1 - t));
        double after = Math.max(0, (now - p.start() - p.duration()) / FADE);
        float tail = (float) Math.clamp(Math.max(0, head - LENGTH) + after * LENGTH, 0.0, 1.0);
        if (head - tail < 1e-4f) {
            return Optional.empty();
        }
        var a = from.get().plus(new Vec3(0, LIFT, 0));
        var b = to.get().plus(new Vec3(0, LIFT, 0));
        float arc = p.ribbon().arc();
        var points = new ArrayList<Vec3>(POINTS);
        for (int i = 0; i < POINTS; i++) {
            float s = tail + (head - tail) * i / (POINTS - 1);
            points.add(a.plus(b.minus(a).times(s)).plus(new Vec3(0, 4 * arc * s * (1 - s), 0)));
        }
        return Optional.of(new RibbonPath(points, p.ribbon().colour(), p.ribbon().width(), (float) (1 - Math.min(1, after))));
    }

    private static Optional<RibbonPath> trail(Playing p, double now, Positions positions) {
        double end = p.start() + p.duration();
        double head = Math.min(now, end);
        double tail = Math.max(p.start(), now - TRAIL);
        if (head - tail < 1e-4) {
            return Optional.empty();
        }
        var points = new ArrayList<Vec3>(POINTS);
        for (int i = 0; i < POINTS; i++) {
            var at = positions.of(p.target(), tail + (head - tail) * i / (POINTS - 1));
            if (at.isEmpty()) {
                return Optional.empty();
            }
            points.add(at.get().plus(new Vec3(0, LIFT, 0)));
        }
        double after = Math.max(0, (now - end) / FADE);
        return Optional.of(new RibbonPath(points, p.ribbon().colour(), p.ribbon().width(), (float) (1 - Math.min(1, after))));
    }
}
