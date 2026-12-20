package io.github.digitalsmile.tavern.render.vfx.card;

import io.github.digitalsmile.tavern.render.vfx.Effect;
import io.github.digitalsmile.tavern.render.vfx.Layer;

import java.util.ArrayList;
import java.util.List;

/// Design system 6.5's budgets for one effect (ADR 0070): blocking time up to 1.2 s for a bronze
/// card, 2.0 s for a gold one and 3.0 s for a leader; at most [#PARTICLES] particles, [#LIGHTS]
/// dynamic lights and one distortion layer. An effect's time is when its last layer ends, marks on
/// the table aside (they stay for seconds and block nothing).
public enum Budget {
    BRONZE(1.2),
    GOLD(2.0),
    LEADER(3.0);

    /// The most particles an effect may make, the most lights and the most distortion layers.
    public static final int PARTICLES = 2000;
    public static final int LIGHTS = 2;
    public static final int RIPPLES = 1;

    private final double seconds;

    Budget(double seconds) {
        this.seconds = seconds;
    }

    /// Its blocking time, in seconds at speed ×1.
    public double seconds() {
        return seconds;
    }

    /// How long `effect` blocks, in seconds at speed ×1: until its last layer ends, marks on the
    /// table aside.
    public static double time(Effect effect) {
        return effect.layers().stream().filter(layer -> !(layer instanceof Layer.Decal))
                .mapToDouble(Layer::end).max().orElse(0);
    }

    /// What `effect` spends over this budget, one line each; empty when it keeps to it.
    public List<String> check(Effect effect) {
        var out = new ArrayList<String>();
        double end = time(effect);
        // Times are floats in the entries: 1.2f is a hair over 1.2.
        if (end > seconds + 1e-4) {
            out.add("lasts %.2f s, over %.1f s".formatted(end, seconds));
        }
        int particles = effect.layers().stream().filter(Layer.Burst.class::isInstance)
                .mapToInt(layer -> ((Layer.Burst) layer).emitter().count()).sum();
        if (particles > PARTICLES) {
            out.add(particles + " particles, over " + PARTICLES);
        }
        long lights = effect.layers().stream().filter(Layer.Light.class::isInstance).count();
        if (lights > LIGHTS) {
            out.add(lights + " lights, over " + LIGHTS);
        }
        long ripples = effect.layers().stream().filter(Layer.Ripple.class::isInstance).count();
        if (ripples > RIPPLES) {
            out.add(ripples + " distortion layers, over " + RIPPLES);
        }
        return out;
    }
}
