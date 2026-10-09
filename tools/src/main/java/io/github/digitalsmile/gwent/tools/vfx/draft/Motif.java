package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.vfx.Flavor;
import io.github.digitalsmile.gwent.tools.vfx.draft.DraftLayer.Burst;
import io.github.digitalsmile.gwent.tools.vfx.draft.DraftLayer.Light;
import io.github.digitalsmile.gwent.tools.vfx.draft.DraftLayer.Shake;
import io.github.digitalsmile.gwent.tools.vfx.draft.DraftLayer.Track;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// What a drafted effect shows (ADR 0140): the picture of an ability's leading verb, or of the
/// hazard it names. Each motif makes its layers at a [Scale] in a faction's [Palette]; a gold card
/// adds a light, a leader a larger burst, a light and a sweep. The colours are the class library's
/// tokens (`EffectLibrary`, ADR 0063, ADR 0068), so a drafted effect reads as the status or the hit
/// it shows.
public enum Motif {
    /// Damage to one unit: steel sparks and a flash.
    STRIKE,
    /// Damage to many (all, each, a row, split, random): more sparks, a flash and a shake.
    VOLLEY,
    /// A duel, a clash: two clashes of sparks.
    DUEL,
    /// Lock: chains snapping, a steel flash, a jolt and shards.
    LOCK,
    /// Poison: venom droplets and a green glow.
    POISON,
    /// Bleeding, Drain: blood droplets and a red glow.
    BLEED,
    /// Seize, Charm, Spying: arcane motes and a violet sweep.
    SEIZE,
    /// Banish, Doomed given: ghostly motes and a pale glow.
    BANISH,
    /// Consume: dark blood and the faction's glow.
    CONSUME,
    /// Destroy: a fire flash, ember sparks, a shake; embers on a gold card.
    DESTROY,
    /// Purify, Reset: white motes and a soft flash.
    PURIFY,
    /// Shield, Armor, Resilience: a golden ring and glow.
    SHIELD,
    /// Heal, Vitality: green-white motes and a glow.
    HEAL,
    /// Boost, Strengthen: a green ring and glow.
    BOOST,
    /// Spawn, Summon: dust, the faction's motes and glow.
    SPAWN,
    /// Create, Draw, Play, Return, Swap: golden motes and a sweep.
    DRAW,
    /// Move: the faction's sweep and motes.
    MOVE,
    /// Transform, a power set: the faction's motes, a flash and a sweep.
    TRANSFORM,
    /// Another ability triggered (a Deathwish, a Thrive): ghostly motes and a violet glow.
    RITUAL,
    /// Frost: ice shards and a cold glow.
    FROST,
    /// Fog: grey motes, no light.
    FOG,
    /// Rain: blue droplets and a glow.
    RAIN,
    /// Storm: lightning's flash and sparks.
    STORM,
    /// Blood Moon: blood droplets and a deep red glow.
    BLOOD_MOON,
    /// Dragon's Dream, Cataclysm: fire sparks and a glow.
    DREAM,
    /// Clear Skies, a Boon: warm motes and a glow.
    CLEAR,
    /// No verb to show: the faction's ring and glow.
    PRESENCE;

    /// How strongly a drafted glow tints its card: it lies over the class effect's own glow, so a full
    /// one floods a card with one colour (ADR 0140).
    static final float GLOW = 0.6f;

    static final Vec3 STEEL = new Vec3(1.4f, 1.5f, 1.7f);
    static final Vec3 GOLD = new Vec3(2.2f, 1.8f, 0.9f);
    static final Vec3 EMBER = new Vec3(2.8f, 1.0f, 0.25f);
    static final Vec3 WHITE = new Vec3(2.6f, 2.6f, 2.7f);
    static final Vec3 LIGHT = new Vec3(2.4f, 2.2f, 1.6f);
    static final Vec3 GHOST = new Vec3(0.8f, 2.2f, 1.2f);
    static final Vec3 GHOST_GLOW = new Vec3(0.5f, 1.4f, 0.8f);
    static final Vec3 BOOST_GREEN = new Vec3(1.0f, 2.2f, 1.0f);
    static final Vec3 HEAL_WHITE = new Vec3(1.6f, 2.2f, 1.6f);
    static final Vec3 VITALITY_GREEN = new Vec3(0.9f, 2.3f, 1.3f);
    static final Vec3 SHIELD_GOLD = new Vec3(2.3f, 2.0f, 0.95f);
    static final Vec3 POISON_GREEN = new Vec3(1.0f, 2.3f, 0.55f);
    static final Vec3 VENOM = new Vec3(0.3f, 0.6f, 0.1f);
    static final Vec3 BLOOD = new Vec3(0.55f, 0.03f, 0.07f);
    static final Vec3 BLOOD_GLOW = new Vec3(2.0f, 0.2f, 0.2f);
    static final Vec3 DARK_BLOOD = new Vec3(0.45f, 0.05f, 0.07f);
    static final Vec3 MOON_GLOW = new Vec3(1.4f, 0.2f, 0.15f);
    static final Vec3 VIOLET = new Vec3(1.1f, 0.8f, 1.8f);
    static final Vec3 ICE = new Vec3(1.4f, 1.8f, 2.4f);
    static final Vec3 COLD = new Vec3(0.7f, 1.1f, 1.6f);
    static final Vec3 GREY = new Vec3(0.5f, 0.5f, 0.48f);
    static final Vec3 RAIN_BLUE = new Vec3(0.5f, 0.8f, 1.4f);
    static final Vec3 RAIN_GLOW = new Vec3(0.6f, 0.9f, 1.5f);
    static final Vec3 FIRE_GLOW = new Vec3(1.8f, 0.7f, 0.2f);

    /// The flavor its own effect is drawn in when it is not the faction's: a status's or a
    /// hazard's own.
    public Optional<Flavor> flavor() {
        return Optional.ofNullable(switch (this) {
            case POISON -> Flavor.POISON;
            case BLEED, BLOOD_MOON -> Flavor.BLOOD;
            case SEIZE -> Flavor.ARCANE;
            case DESTROY, DREAM -> Flavor.FIRE;
            case FROST -> Flavor.FROST;
            case STORM -> Flavor.LIGHTNING;
            default -> null;
        });
    }

    /// Whether it drops the class effect's light and adds none: fog hides.
    public boolean unlit() {
        return this == FOG;
    }

    /// Its layers at `scale` in `palette`.
    public List<DraftLayer> layers(Scale scale, Palette palette) {
        var out = new ArrayList<DraftLayer>(core(scale, palette));
        var main = main(palette);
        if (scale.lit() && !unlit()) {
            out.add(new Light(main, scale.leader() ? 2.2f : 1.6f, scale.at(0), scale.leader() ? 0.6f : 0.4f));
        }
        if (scale.leader()) {
            out.add(new Track("sweep", main, 1, scale.at(0.2f), 0.5f));
        }
        return List.copyOf(out);
    }

    /// The colour its light and a leader's sweep take.
    Vec3 main(Palette palette) {
        return switch (this) {
            case STRIKE, VOLLEY, DUEL, LOCK -> STEEL;
            case POISON -> POISON_GREEN;
            case BLEED, BLOOD_MOON -> BLOOD_GLOW;
            case SEIZE -> VIOLET;
            case BANISH, RITUAL -> GHOST;
            case CONSUME, SPAWN, MOVE, TRANSFORM, PRESENCE -> palette.spark();
            case DESTROY, DREAM -> EMBER;
            case PURIFY -> WHITE;
            case SHIELD -> SHIELD_GOLD;
            case HEAL -> VITALITY_GREEN;
            case BOOST -> BOOST_GREEN;
            case DRAW -> GOLD;
            case FROST -> ICE;
            case FOG -> GREY;
            case RAIN -> RAIN_BLUE;
            case STORM -> Flavor.LIGHTNING.spark();
            case CLEAR -> LIGHT;
        };
    }

    private List<DraftLayer> core(Scale s, Palette p) {
        return switch (this) {
            case STRIKE -> List.of(Burst.of("sparks", STEEL, s.count(20), 0.08f, s.at(0)),
                    new Track("flash", STEEL, 1, s.at(0), 0.12f));
            case VOLLEY -> List.of(Burst.of("sparks", STEEL, s.count(30), 0.08f, s.at(0)),
                    new Track("flash", STEEL, 1, s.at(0), 0.12f), new Shake(0.012f, s.at(0), 0.2f));
            case DUEL -> List.of(Burst.of("sparks", STEEL, s.count(20), 0.08f, s.at(0)),
                    Burst.of("sparks", STEEL, s.count(20), 0.08f, s.at(0.25f)),
                    new Track("flash", STEEL, 1, s.at(0.25f), 0.12f));
            case LOCK -> List.of(new Track("flash", STEEL, 1, s.at(0), 0.12f), new Track("jolt", STEEL, 1, s.at(0), 0.25f),
                    Burst.of("shards", STEEL, s.count(12), 0.05f, s.at(0)));
            case POISON -> List.of(Burst.of("droplets", VENOM, s.count(20), 0.03f, s.at(0)),
                    new Track("glow", POISON_GREEN, GLOW, s.at(0), 0.4f));
            case BLEED -> List.of(Burst.of("droplets", BLOOD, s.count(20), 0.03f, s.at(0)),
                    new Track("glow", BLOOD_GLOW, GLOW, s.at(0), 0.4f));
            case SEIZE -> List.of(Burst.motes(Flavor.ARCANE.spark(), s.count(24), 0.6f, 0.9f, s.at(0)),
                    new Track("sweep", VIOLET, 1, s.at(0), 0.4f));
            case BANISH -> List.of(Burst.motes(GHOST, s.count(24), 0.6f, 0.9f, s.at(0)),
                    new Track("glow", GHOST_GLOW, GLOW, s.at(0), 0.5f));
            case RITUAL -> List.of(Burst.motes(GHOST, s.count(24), 0.6f, 0.9f, s.at(0)),
                    new Track("glow", VIOLET, GLOW, s.at(0), 0.5f));
            case CONSUME -> List.of(Burst.of("droplets", DARK_BLOOD, s.count(20), 0.03f, s.at(0)),
                    new Track("glow", p.glow(), GLOW, s.at(0), 0.5f));
            case DESTROY -> {
                var layers = new ArrayList<DraftLayer>(List.of(new Track("flash", EMBER, 1, s.at(0), 0.12f),
                        Burst.of("sparks", EMBER, s.count(20), 0.08f, s.at(0)), new Shake(0.015f, s.at(0), 0.2f)));
                if (s.lit()) {
                    layers.add(Burst.uncoloured("embers", s.count(16), s.at(0)));
                }
                yield layers;
            }
            case PURIFY -> List.of(Burst.motes(WHITE, s.count(24), 0.6f, 0.9f, s.at(0)),
                    new Track("flash", WHITE, 0.6f, s.at(0), 0.15f));
            case SHIELD -> List.of(Burst.of("ring", SHIELD_GOLD, s.count(40), 0.01f, s.at(0)),
                    new Track("glow", SHIELD_GOLD, GLOW, s.at(0), 0.5f));
            case HEAL -> List.of(Burst.motes(HEAL_WHITE, s.count(30), 0.6f, 0.9f, s.at(0)),
                    new Track("glow", VITALITY_GREEN, GLOW, s.at(0), 0.5f));
            case BOOST -> List.of(Burst.of("ring", BOOST_GREEN, s.count(32), 0.01f, s.at(0)),
                    new Track("glow", BOOST_GREEN, GLOW, s.at(0), 0.5f));
            case SPAWN -> List.of(Burst.lightDust(s.at(0)), Burst.motes(p.spark(), s.count(24), 0.6f, 0.9f, s.at(0)),
                    new Track("glow", p.glow(), GLOW, s.at(0), 0.5f));
            case DRAW -> List.of(Burst.motes(GOLD, s.count(24), 0.6f, 0.9f, s.at(0)),
                    new Track("sweep", GOLD, 0.8f, s.at(0), 0.4f));
            case MOVE -> List.of(new Track("sweep", p.spark(), 1, s.at(0), 0.4f),
                    Burst.motes(p.spark(), s.count(16), 0.5f, 0.8f, s.at(0)));
            case TRANSFORM -> List.of(Burst.motes(p.spark(), s.count(24), 0.6f, 0.9f, s.at(0)),
                    new Track("flash", p.spark(), 0.8f, s.at(0), 0.15f), new Track("sweep", p.glow(), 0.8f, s.at(0.1f), 0.4f));
            case FROST -> List.of(Burst.of("shards", ICE, s.count(24), 0.05f, s.at(0)),
                    new Track("glow", COLD, GLOW, s.at(0), 0.5f));
            case FOG -> List.of(Burst.motes(GREY, s.count(30), 0.7f, 1.0f, s.at(0)));
            case RAIN -> List.of(Burst.of("droplets", RAIN_BLUE, s.count(30), 0.05f, s.at(0)),
                    new Track("glow", RAIN_GLOW, GLOW, s.at(0), 0.4f));
            case STORM -> List.of(new Track("flash", Flavor.LIGHTNING.spark(), 1, s.at(0), 0.12f),
                    Burst.of("sparks", Flavor.LIGHTNING.spark(), s.count(24), 0.08f, s.at(0)));
            case BLOOD_MOON -> List.of(Burst.of("droplets", BLOOD, s.count(24), 0.03f, s.at(0)),
                    new Track("glow", MOON_GLOW, GLOW, s.at(0), 0.5f));
            case DREAM -> List.of(Burst.of("sparks", Flavor.FIRE.spark(), s.count(24), 0.08f, s.at(0)),
                    new Track("glow", FIRE_GLOW, GLOW, s.at(0), 0.5f));
            case CLEAR -> List.of(Burst.motes(LIGHT, s.count(30), 0.6f, 0.9f, s.at(0)),
                    new Track("glow", LIGHT, GLOW, s.at(0), 0.4f));
            case PRESENCE -> List.of(Burst.of("ring", p.spark(), s.count(40), 0.01f, s.at(0)),
                    new Track("glow", p.glow(), GLOW, s.at(0), 0.5f));
        };
    }
}
