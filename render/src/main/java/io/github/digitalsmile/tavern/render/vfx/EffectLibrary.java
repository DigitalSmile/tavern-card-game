package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.particle.Bursts;
import io.github.digitalsmile.tavern.render.particle.Range;
import io.github.digitalsmile.tavern.render.vfx.Layer.Burst;
import io.github.digitalsmile.tavern.render.vfx.Layer.Decal;
import io.github.digitalsmile.tavern.render.vfx.Layer.Impulse;
import io.github.digitalsmile.tavern.render.vfx.Layer.Light;
import io.github.digitalsmile.tavern.render.vfx.Layer.Ribbon;
import io.github.digitalsmile.tavern.render.vfx.Layer.Ripple;
import io.github.digitalsmile.tavern.render.vfx.Layer.Shake;
import io.github.digitalsmile.tavern.render.vfx.Layer.Track;

import java.util.ArrayList;
import java.util.List;

/// The class effects of design system 6.2 and the statuses of 6.3 (ADR 0063, ADR 0064, ADR 0067,
/// ADR 0068), built from [Bursts], card-surface tracks, shakes, lights, ribbons, decals, ripples and
/// screen impulses, in a [Flavor]. Times are seconds at speed ×1, from the start of the beat that
/// plays them; a card that travels in its beat (a summon, a move) is met where it arrives,
/// `dur-move` in. An effect keeps to design system 6.5's budget: at most two lights and one
/// distortion layer.
///
/// A damage from a source on the board (design system 7: "windup, travel, impact, number punch:
/// 120 + 220–300 + 80 ms") glows on its source, flies to its target as a projectile, and hits at
/// [#impactAt]; the presenter changes the number then.
public final class EffectLibrary {

    /// `dur-move` (design system 1.3): when a card that travels in its beat arrives.
    static final double ARRIVAL = 0.38;
    /// A sourced damage's windup on its source and its projectile's flight.
    static final double WINDUP = 0.12;
    static final double TRAVEL = 0.25;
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
    /// The statuses' colour tokens (colors.json: shield, poison, bleeding, vitality, veil), made HDR
    /// (ADR 0068); blood covers, so it stays dark.
    static final Vec3 SHIELD_GOLD = new Vec3(2.3f, 2.0f, 0.95f);
    static final Vec3 POISON_GREEN = new Vec3(1.0f, 2.3f, 0.55f);
    static final Vec3 BLOOD = new Vec3(0.55f, 0.03f, 0.07f);
    static final Vec3 BLOOD_FLASH = new Vec3(2.0f, 0.15f, 0.3f);
    static final Vec3 VITALITY_GREEN = new Vec3(0.9f, 2.3f, 1.3f);
    static final Vec3 VEIL_VIOLET = new Vec3(1.7f, 1.3f, 2.8f);
    /// The table's shake when a card lands (design system 6.2: bronze 0.01 wu, gold 0.025 wu).
    static final float BRONZE_SHAKE = 0.01f;
    static final float GOLD_SHAKE = 0.025f;
    /// A leader's ability (design system 7: "flare, vignette, stinger, then its effect", `dur-epic`):
    /// how long its flare burns, how far its vignette deepens, how far its colours split at the edge
    /// (screen heights) and for how long.
    static final double FLARE = 1.0;
    static final float LEADER_VIGNETTE = 0.35f;
    static final float LEADER_CHROMATIC = 0.006f;
    static final double LEADER_SPLIT = 0.45;
    /// How strongly the flare touches the leader's own card (ADR 0126): its flash, its glow, and the
    /// flare's light over the slot, as a share of gold, and how high that light hangs.
    static final float LEADER_FLASH = 0.2f;
    static final float LEADER_GLOW = 0.15f;
    static final float LEADER_LIGHT = 0.3f;
    static final float LEADER_LIFT = 1.0f;
    /// A gold card's landing splits the colours a little too: a heavy impact (design system 4).
    static final float GOLD_CHROMATIC = 0.0025f;

    private EffectLibrary() {
    }

    /// The class effect of `kind` in `flavor`, for a gold card or a bronze one, with no source on the
    /// board.
    public static Effect of(EffectClass kind, Flavor flavor, boolean gold) {
        return of(kind, flavor, gold, false);
    }

    /// When `kind`'s impact comes, in seconds at speed ×1 from the start of its beat: after a sourced
    /// damage's windup and flight, else at once. The presenter changes the numbers then.
    public static double impactAt(EffectClass kind, boolean sourced) {
        return kind == EffectClass.DAMAGE && sourced ? WINDUP + TRAVEL : 0;
    }

    /// The class effect of `kind` in `flavor`, for a gold card or a bronze one; `sourced` when its
    /// source is on the board, for the layers on the source.
    public static Effect of(EffectClass kind, Flavor flavor, boolean gold, boolean sourced) {
        var layers = switch (kind) {
            case DEPLOY -> deploy(gold);
            case DAMAGE -> damage(flavor, sourced);
            case BOOST -> boost();
            case HEAL -> heal();
            case ARMOR_GAIN -> armorGain();
            case ARMOR_BREAK -> armorBreak();
            case DESTROY -> destroy(flavor);
            case BANISH -> banish();
            case SPAWN -> spawn(flavor);
            case SUMMON -> summon(flavor);
            case RESURRECT -> resurrect();
            case MOVE -> move();
            case SEIZE -> seize(flavor);
            case ORDER -> order(flavor);
            case TRANSFORM -> transform();
            case LEADER -> leader(flavor);
            case SHIELD -> shield();
            case SHIELD_BREAK -> shieldBreak();
            case LOCK -> lock();
            case POISON -> poison();
            case BLEEDING -> bleeding();
            case VITALITY -> vitality();
            case VEIL -> veil();
            case CAST -> cast(flavor);
            case DEATHWISH -> deathwish(flavor);
            case TICK -> tick(flavor);
        };
        return new Effect(kind, flavor, List.copyOf(layers));
    }

    private static List<Layer> deploy(boolean gold) {
        var layers = new ArrayList<Layer>();
        layers.add(new Burst(Bursts.deployDust(gold), 0, 0));
        layers.add(new Shake(gold ? GOLD_SHAKE : BRONZE_SHAKE, 0, 0.18));
        layers.add(new Decal(DecalKind.DUST_RING, gold ? 1.7f : 1.4f, 0, 3.0));
        if (gold) {
            layers.add(new Track(SurfaceKind.SWEEP, GOLD, 1, 0.05, 0.4));
            layers.add(new Ripple(0.012f, 1.5f, 0, 0.45));
            layers.add(new Impulse(ImpulseKind.CHROMATIC, GOLD_CHROMATIC, 0, 0.25));
        }
        return layers;
    }

    private static List<Layer> damage(Flavor flavor, boolean sourced) {
        var layers = new ArrayList<Layer>();
        double impact = impactAt(EffectClass.DAMAGE, sourced);
        if (sourced) {
            layers.add(new Track(SurfaceKind.GLOW, flavor.glow(), 1, 0, WINDUP, Anchor.SOURCE));
            layers.add(new Ribbon(RibbonKind.PROJECTILE, flavor.spark(), 0.09f, 0.35f, WINDUP, TRAVEL));
        }
        layers.add(new Burst(Bursts.sparks(flavor.spark(), 36), 0.05f, impact));
        layers.add(new Track(SurfaceKind.FLASH, DAMAGE, 1, impact, 0.12));
        // Design system 5: "a 0.03 wu shake over 160 ms".
        layers.add(new Track(SurfaceKind.JOLT, DAMAGE, 0.03f, impact, 0.16));
        layers.add(new Light(flavor.spark().times(0.7f), 1.6f, 0.25f, impact, 0.25));
        return layers;
    }

    private static List<Layer> boost() {
        return List.of(new Burst(Bursts.motes(BOOST, 28, Range.of(0.6f, 1.0f)), 0.02f, 0),
                new Track(SurfaceKind.SWEEP, BOOST, 1, 0, 0.3),
                new Light(BOOST.times(0.4f), 1.2f, 0.3f, 0, 0.35));
    }

    private static List<Layer> heal() {
        return List.of(new Burst(Bursts.motes(HEAL, 24, Range.of(0.9f, 1.4f)), 0.02f, 0),
                new Track(SurfaceKind.SWEEP, HEAL, 1, 0, 0.5),
                new Light(HEAL.times(0.3f), 1.2f, 0.3f, 0, 0.5));
    }

    private static List<Layer> armorGain() {
        return List.of(new Track(SurfaceKind.SWEEP, STEEL, 1, 0, 0.25),
                new Burst(Bursts.motes(STEEL, 12, Range.of(0.4f, 0.7f)), 0.02f, 0));
    }

    private static List<Layer> armorBreak() {
        return List.of(new Burst(Bursts.shards(24), 0.05f, 0),
                new Track(SurfaceKind.FLASH, STEEL, 1, 0, 0.12),
                new Track(SurfaceKind.JOLT, STEEL, 0.02f, 0, 0.14),
                new Light(STEEL.times(0.5f), 1.2f, 0.2f, 0, 0.2));
    }

    /// Design system 7: a pause at zero, then the dissolve. Fire burns in embers; another flavor (a
    /// second Poison's, ADR 0068) dissolves in its own light.
    private static List<Layer> destroy(Flavor flavor) {
        var burn = flavor == Flavor.FIRE ? EMBER : flavor.spark();
        return List.of(new Track(SurfaceKind.DISSOLVE, burn, 1, 0.1, 0.45),
                new Burst(flavor == Flavor.FIRE ? Bursts.embers(50)
                        : Bursts.motes(flavor.spark(), 40, Range.of(0.6f, 1.1f)), 0, 0.15),
                new Burst(Bursts.ash(30), 0, 0.25),
                new Light(burn.times(0.6f), 1.4f, 0.2f, 0.1, 0.6),
                new Decal(DecalKind.SCORCH, 1.1f, 0.25, 8));
    }

    /// Design system 6.2: "white dissolve with distortion".
    private static List<Layer> banish() {
        return List.of(new Track(SurfaceKind.FLASH, WHITE, 1, 0, 0.15),
                new Track(SurfaceKind.DISSOLVE, WHITE, 1, 0, 0.35),
                new Ripple(0.02f, 1.2f, 0, 0.4));
    }

    private static List<Layer> spawn(Flavor flavor) {
        return List.of(new Track(SurfaceKind.MATERIALIZE, LIGHT, 1, 0, 0.4),
                new Track(SurfaceKind.FLASH, LIGHT, 1, 0.3, 0.15),
                new Burst(Bursts.motes(flavor.spark(), 16, Range.of(0.4f, 0.8f)), 0.02f, 0.3),
                new Light(LIGHT.times(0.4f), 1.3f, 0.3f, 0.3, 0.3));
    }

    private static List<Layer> summon(Flavor flavor) {
        return List.of(new Ribbon(RibbonKind.TRAIL, flavor.glow(), 0.12f, 0, 0, ARRIVAL),
                new Burst(Bursts.lightDust(), 0, ARRIVAL),
                new Shake(BRONZE_SHAKE * 0.6f, ARRIVAL, 0.15),
                new Decal(DecalKind.DUST_RING, 1.2f, ARRIVAL, 2.0));
    }

    private static List<Layer> resurrect() {
        return List.of(new Ribbon(RibbonKind.TRAIL, GHOST, 0.14f, 0, 0, ARRIVAL),
                new Track(SurfaceKind.MATERIALIZE, GHOST, 1, 0, ARRIVAL),
                new Burst(Bursts.motes(GHOST, 20, Range.of(0.5f, 0.9f)), 0.02f, ARRIVAL));
    }

    private static List<Layer> move() {
        return List.of(new Burst(Bursts.lightDust(), 0, ARRIVAL));
    }

    /// Design system 6.2: "board light flicker".
    private static List<Layer> seize(Flavor flavor) {
        return List.of(new Ribbon(RibbonKind.TRAIL, flavor.spark(), 0.14f, 0, 0, ARRIVAL),
                new Light(flavor.glow().times(0.6f), 2.2f, 0.4f, 0, ARRIVAL),
                new Burst(Bursts.lightDust(), 0, ARRIVAL));
    }

    private static List<Layer> order(Flavor flavor) {
        return List.of(new Burst(Bursts.ring(flavor.spark(), 48), 0.01f, 0),
                new Track(SurfaceKind.GLOW, flavor.glow(), 1, 0, 0.25),
                new Light(flavor.glow().times(0.6f), 1.3f, 0.2f, 0, 0.3));
    }

    private static List<Layer> transform() {
        return List.of(new Track(SurfaceKind.FLASH, WHITE, 1, 0, 0.25),
                new Track(SurfaceKind.GLOW, WHITE, 1, 0, 0.25),
                new Light(WHITE.times(0.4f), 1.3f, 0.3f, 0, 0.3));
    }

    /// Design system 6.2: "flare from the leader slot, vignette pulse, chromatic impulse". The flare
    /// lights the table around the slot; the card itself only flashes at its rim and glows faintly, so
    /// its art stays readable (ADR 0126: at full strength the card washed out to a glowing slab).
    private static List<Layer> leader(Flavor flavor) {
        return List.of(new Track(SurfaceKind.FLASH, GOLD, LEADER_FLASH, 0, 0.3),
                new Track(SurfaceKind.GLOW, flavor.glow(), LEADER_GLOW, 0, FLARE),
                new Light(GOLD.times(LEADER_LIGHT), 3.0f, LEADER_LIFT, 0, FLARE),
                new Burst(Bursts.ring(flavor.spark(), 72), 0.02f, 0),
                new Burst(Bursts.motes(flavor.spark(), 40, Range.of(0.7f, 1.0f)), 0.05f, 0.1),
                new Impulse(ImpulseKind.VIGNETTE, LEADER_VIGNETTE, 0, FLARE),
                new Impulse(ImpulseKind.CHROMATIC, LEADER_CHROMATIC, 0.05, LEADER_SPLIT));
    }

    // The statuses of design system 6.3 (ADR 0068): their looks stay on the card (card.frag); these
    // play as they come, go or tick.

    private static List<Layer> shield() {
        return List.of(new Track(SurfaceKind.SWEEP, SHIELD_GOLD, 1, 0, 0.35),
                new Track(SurfaceKind.FLASH, SHIELD_GOLD, 0.6f, 0, 0.2),
                new Light(SHIELD_GOLD.times(0.35f), 1.2f, 0.3f, 0, 0.35));
    }

    private static List<Layer> shieldBreak() {
        return List.of(new Track(SurfaceKind.FLASH, SHIELD_GOLD, 1, 0, 0.15),
                new Burst(Bursts.shards(SHIELD_GOLD, 28), 0.05f, 0),
                new Track(SurfaceKind.JOLT, SHIELD_GOLD, 0.015f, 0, 0.14),
                new Light(SHIELD_GOLD.times(0.5f), 1.3f, 0.25f, 0, 0.25));
    }

    private static List<Layer> lock() {
        return List.of(new Track(SurfaceKind.FLASH, STEEL, 0.8f, 0, 0.12),
                new Track(SurfaceKind.JOLT, STEEL, 0.012f, 0, 0.12),
                new Burst(Bursts.shards(10), 0.05f, 0));
    }

    private static List<Layer> poison() {
        return List.of(new Track(SurfaceKind.FLASH, POISON_GREEN, 0.7f, 0, 0.2),
                new Track(SurfaceKind.GLOW, POISON_GREEN, 0.6f, 0, 0.5),
                new Burst(Bursts.motes(POISON_GREEN, 24, Range.of(0.8f, 1.3f)), 0.02f, 0));
    }

    private static List<Layer> bleeding() {
        return List.of(new Track(SurfaceKind.FLASH, BLOOD_FLASH, 0.6f, 0, 0.15),
                new Burst(Bursts.droplets(BLOOD, 14), 0.03f, 0));
    }

    private static List<Layer> vitality() {
        return List.of(new Track(SurfaceKind.GLOW, VITALITY_GREEN, 1, 0, 0.45),
                new Burst(Bursts.ring(VITALITY_GREEN, 24), 0.01f, 0),
                new Light(VITALITY_GREEN.times(0.3f), 1.1f, 0.3f, 0, 0.45));
    }

    private static List<Layer> veil() {
        return List.of(new Track(SurfaceKind.SWEEP, VEIL_VIOLET, 1, 0, 0.4),
                new Burst(Bursts.motes(VEIL_VIOLET, 16, Range.of(0.6f, 1.0f)), 0.02f, 0));
    }

    // A card's own moments (ADR 0070): what plays when no entry says otherwise.

    private static List<Layer> cast(Flavor flavor) {
        return List.of(new Track(SurfaceKind.FLASH, flavor.spark(), 0.8f, 0, 0.15),
                new Track(SurfaceKind.GLOW, flavor.glow(), 1, 0, 0.4),
                new Light(flavor.glow().times(0.5f), 1.4f, 0.3f, 0, 0.4));
    }

    private static List<Layer> deathwish(Flavor flavor) {
        return List.of(new Track(SurfaceKind.GLOW, flavor.glow(), 1, 0, 0.35),
                new Burst(Bursts.motes(flavor.spark(), 20, Range.of(0.7f, 1.1f)), 0.02f, 0));
    }

    private static List<Layer> tick(Flavor flavor) {
        return List.of(new Track(SurfaceKind.GLOW, flavor.glow(), 0.7f, 0, 0.25),
                new Burst(Bursts.ring(flavor.spark(), 20), 0.01f, 0));
    }
}
