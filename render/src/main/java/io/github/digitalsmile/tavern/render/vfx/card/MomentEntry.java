package io.github.digitalsmile.tavern.render.vfx.card;

import io.github.digitalsmile.tavern.render.vfx.Effect;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.EffectLibrary;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.Layer;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/// One moment of a card's effect entry (ADR 0070; design system 6.5: "an entry extends a class effect
/// and overrides or adds layers"): how far it is settled, and for an own effect, the class it
/// extends, its flavor, the layer kinds it drops from that class effect and the layers it adds.
///
/// @param coverage own, class or todo
/// @param base     the class it extends; empty for the class the cue names
/// @param flavor   its flavor; empty for the cue's (the card's faction's)
/// @param drop     the kinds of the class effect's layers it leaves out
/// @param layers   the layers it adds, timed from the effect's start at speed ×1
/// @param capture  the reference capture of the original it was matched against, if any
public record MomentEntry(Coverage coverage, Optional<EffectClass> base, Optional<Flavor> flavor, Set<LayerKind> drop,
                          List<Layer> layers, Optional<String> capture) {

    public MomentEntry {
        Objects.requireNonNull(coverage, "coverage");
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(flavor, "flavor");
        Objects.requireNonNull(capture, "capture");
        drop = Set.copyOf(drop);
        layers = List.copyOf(layers);
        boolean changes = base.isPresent() || flavor.isPresent() || !drop.isEmpty() || !layers.isEmpty();
        if (coverage == Coverage.OWN && !changes) {
            throw new IllegalArgumentException("an own effect changes its class effect");
        }
        if (coverage != Coverage.OWN && changes) {
            throw new IllegalArgumentException("a " + coverage.key() + " entry plays the class effect as it is");
        }
    }

    /// A moment the class effect is right for.
    public static final MomentEntry CLASS = new MomentEntry(Coverage.CLASS, Optional.empty(), Optional.empty(), Set.of(),
            List.of(), Optional.empty());
    /// A moment not settled yet.
    public static final MomentEntry TODO = new MomentEntry(Coverage.TODO, Optional.empty(), Optional.empty(), Set.of(),
            List.of(), Optional.empty());

    /// The effect of this moment for a cue of class `kind` in `flavor`, for a gold card or a bronze
    /// one, `sourced` when its source is on the board: its class effect, changed by this entry when
    /// it is its own.
    public Effect effect(EffectClass kind, Flavor flavor, boolean gold, boolean sourced) {
        var classEffect = EffectLibrary.of(base.orElse(kind), this.flavor.orElse(flavor), gold, sourced);
        if (coverage != Coverage.OWN) {
            return classEffect;
        }
        var out = new ArrayList<Layer>();
        for (var layer : classEffect.layers()) {
            if (!drop.contains(LayerKind.of(layer))) {
                out.add(layer);
            }
        }
        out.addAll(layers);
        return new Effect(classEffect.kind(), classEffect.flavor(), out);
    }
}
