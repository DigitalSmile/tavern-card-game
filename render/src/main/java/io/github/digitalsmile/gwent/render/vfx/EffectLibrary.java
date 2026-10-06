package io.github.digitalsmile.gwent.render.vfx;

import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.particle.Bursts;
import io.github.digitalsmile.gwent.render.particle.Range;
import io.github.digitalsmile.gwent.render.vfx.Layer.Burst;
import io.github.digitalsmile.gwent.render.vfx.Layer.Shake;
import io.github.digitalsmile.gwent.render.vfx.Layer.Track;

import java.util.ArrayList;
import java.util.List;

/// The class effects of design system 6.2 (ADR 0063), built from [Bursts], card-surface tracks and
/// shakes, in a [Flavor]. Times are seconds at speed ×1, from the start of the beat that plays them;
/// a card that travels in its beat (a summon, a move) is met where it arrives, `dur-move` in.
public final class EffectLibrary {

    /// `dur-move` (design system 1.3): when a card that travels in its beat arrives.
    static final double ARRIVAL = 0.38;
    /// The colour tokens of a power above and below its printed value (colors.json: boost, damage),
    /// made HDR.
    static final Vec3 DAMAGE = new Vec3(2.4f, 0.22f, 0.2f);
    static final Vec3 BOOST = new Vec3(1.0f, 2.2f, 1.0f);
    static final Vec3 HEAL = new Vec3(1.6f, 2.2f, 1.6f);
    static final Vec3 STEEL = new Vec3(1.4f, 1.5f, 1.7f);
    static final Vec3 GOLD = new Vec3(2.2f, 1.8f, 0.9f);
    static final Vec3 EMBER = new Vec3(2.8f, 1.0f, 0.25f);
    static final Vec3 WHITE = new Vec3(2.6f, 2.6f, 2.7f);
    static final Vec3 LIGHT = new Vec3(2.4f, 2.2f, 1.6f);
    static final Vec3 GHOST = new Vec3(0.8f, 2.2f, 1.2f);
    /// The table's shake when a card lands (design system 6.2: bronze 0.01 wu, gold 0.025 wu).
    static final float BRONZE_SHAKE = 0.01f;
    static final float GOLD_SHAKE = 0.025f;

    private EffectLibrary() {
    }

    /// The class effect of `kind` in `flavor`, for a gold card or a bronze one.
    public static Effect of(EffectClass kind, Flavor flavor, boolean gold) {
        var layers = new ArrayList<Layer>();
        switch (kind) {
            case DEPLOY -> {
                layers.add(new Burst(Bursts.deployDust(gold), 0, 0));
                layers.add(new Shake(gold ? GOLD_SHAKE : BRONZE_SHAKE, 0, 0.18));
                if (gold) {
                    layers.add(new Track(SurfaceKind.SWEEP, GOLD, 1, 0.05, 0.4));
                }
            }
            case DAMAGE -> {
                layers.add(new Burst(Bursts.sparks(flavor.spark(), 36), 0.05f, 0));
                layers.add(new Track(SurfaceKind.FLASH, DAMAGE, 1, 0, 0.12));
                // Design system 5: "a 0.03 wu shake over 160 ms".
                layers.add(new Track(SurfaceKind.JOLT, DAMAGE, 0.03f, 0, 0.16));
            }
            case BOOST -> {
                layers.add(new Burst(Bursts.motes(BOOST, 28, Range.of(0.6f, 1.0f)), 0.02f, 0));
                layers.add(new Track(SurfaceKind.SWEEP, BOOST, 1, 0, 0.3));
            }
            case HEAL -> {
                layers.add(new Burst(Bursts.motes(HEAL, 24, Range.of(0.9f, 1.4f)), 0.02f, 0));
                layers.add(new Track(SurfaceKind.SWEEP, HEAL, 1, 0, 0.5));
            }
            case ARMOR_GAIN -> {
                layers.add(new Track(SurfaceKind.SWEEP, STEEL, 1, 0, 0.25));
                layers.add(new Burst(Bursts.motes(STEEL, 12, Range.of(0.4f, 0.7f)), 0.02f, 0));
            }
            case ARMOR_BREAK -> {
                layers.add(new Burst(Bursts.shards(24), 0.05f, 0));
                layers.add(new Track(SurfaceKind.FLASH, STEEL, 1, 0, 0.12));
                layers.add(new Track(SurfaceKind.JOLT, STEEL, 0.02f, 0, 0.14));
            }
            case DESTROY -> {
                // Design system 7: a pause at zero, then the dissolve.
                layers.add(new Track(SurfaceKind.DISSOLVE, EMBER, 1, 0.1, 0.45));
                layers.add(new Burst(Bursts.embers(50), 0, 0.15));
                layers.add(new Burst(Bursts.ash(30), 0, 0.25));
            }
            case BANISH -> {
                layers.add(new Track(SurfaceKind.FLASH, WHITE, 1, 0, 0.15));
                layers.add(new Track(SurfaceKind.DISSOLVE, WHITE, 1, 0, 0.35));
            }
            case SPAWN -> {
                layers.add(new Track(SurfaceKind.MATERIALIZE, LIGHT, 1, 0, 0.4));
                layers.add(new Track(SurfaceKind.FLASH, LIGHT, 1, 0.3, 0.15));
                layers.add(new Burst(Bursts.motes(flavor.spark(), 16, Range.of(0.4f, 0.8f)), 0.02f, 0.3));
            }
            case SUMMON -> {
                layers.add(new Burst(Bursts.lightDust(), 0, ARRIVAL));
                layers.add(new Shake(BRONZE_SHAKE * 0.6f, ARRIVAL, 0.15));
            }
            case RESURRECT -> {
                layers.add(new Track(SurfaceKind.MATERIALIZE, GHOST, 1, 0, ARRIVAL));
                layers.add(new Burst(Bursts.motes(GHOST, 20, Range.of(0.5f, 0.9f)), 0.02f, ARRIVAL));
            }
            case MOVE -> layers.add(new Burst(Bursts.lightDust(), 0, ARRIVAL));
            case ORDER -> {
                layers.add(new Burst(Bursts.ring(flavor.spark(), 48), 0.01f, 0));
                layers.add(new Track(SurfaceKind.GLOW, flavor.glow(), 1, 0, 0.25));
            }
            case TRANSFORM -> {
                layers.add(new Track(SurfaceKind.FLASH, WHITE, 1, 0, 0.25));
                layers.add(new Track(SurfaceKind.GLOW, WHITE, 1, 0, 0.25));
            }
        }
        return new Effect(kind, flavor, List.copyOf(layers));
    }
}
