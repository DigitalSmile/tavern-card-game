package io.github.digitalsmile.tavern.render.vfx;

import java.util.List;
import java.util.Objects;

/// An effect as data (design system 6; ADR 0063): its class, its flavor, and its layers, timed from
/// its start at speed ×1.
public record Effect(EffectClass kind, Flavor flavor, List<Layer> layers) {

    public Effect {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(flavor, "flavor");
        layers = List.copyOf(layers);
    }

    /// When its last layer ends, in seconds at speed ×1.
    public double end() {
        return layers.stream().mapToDouble(Layer::end).max().orElse(0);
    }
}
