package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.vfx.Layer.Impulse;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// The effects' screen impulses (ADR 0067): each rises over the first [#ATTACK] of its duration and
/// dies away quadratically over the rest. Impulses of a kind playing at once add up; the vignette
/// stops at 1.
public final class Impulses {

    /// The share of an impulse's duration it takes to reach its strength.
    static final double ATTACK = 0.15;

    private final List<Playing> impulses = new ArrayList<>();

    private record Playing(Impulse impulse, double start, double duration) {
    }

    /// Plays `impulse` from `start` (plus its own start times `scale`) for its duration times `scale`.
    public void add(Impulse impulse, double start, double scale) {
        Objects.requireNonNull(impulse, "impulse");
        impulses.add(new Playing(impulse, start + impulse.at() * scale, impulse.duration() * scale));
    }

    /// What the impulses add up to at `now`; ended ones are let go.
    public ScreenImpulse at(double now) {
        impulses.removeIf(p -> now >= p.start() + p.duration());
        float vignette = 0;
        float chromatic = 0;
        for (var p : impulses) {
            if (now < p.start()) {
                continue;
            }
            float amount = p.impulse().strength() * envelope((now - p.start()) / p.duration());
            switch (p.impulse().kind()) {
                case VIGNETTE -> vignette += amount;
                case CHROMATIC -> chromatic += amount;
            }
        }
        return vignette == 0 && chromatic == 0 ? ScreenImpulse.NONE
                : new ScreenImpulse(Math.min(1, vignette), chromatic);
    }

    /// An impulse's share of its strength at `t` (0..1) of its duration.
    static float envelope(double t) {
        if (t < ATTACK) {
            return (float) (t / ATTACK);
        }
        double fall = 1 - (t - ATTACK) / (1 - ATTACK);
        return (float) (fall * fall);
    }

    /// Stops every impulse.
    public void clear() {
        impulses.clear();
    }
}
