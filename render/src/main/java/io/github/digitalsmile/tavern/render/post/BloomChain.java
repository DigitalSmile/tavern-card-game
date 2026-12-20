package io.github.digitalsmile.tavern.render.post;

import dev.goldberry.render.model.PhysicalSize;

import java.util.ArrayList;
import java.util.List;

/// The sizes of the bloom chain's levels (ADR 0060; design system 4, "5-level down/up chain"): the
/// first is half the scene, each next half the one before, rounded down and never below one pixel.
public final class BloomChain {

    /// How many levels the chain has.
    public static final int LEVELS = 5;

    private BloomChain() {
    }

    /// The levels for a scene of `size`, largest first.
    public static List<PhysicalSize> levels(PhysicalSize size) {
        var levels = new ArrayList<PhysicalSize>(LEVELS);
        int width = size.width();
        int height = size.height();
        for (int level = 0; level < LEVELS; level++) {
            width = Math.max(1, width / 2);
            height = Math.max(1, height / 2);
            levels.add(new PhysicalSize(width, height));
        }
        return List.copyOf(levels);
    }
}
