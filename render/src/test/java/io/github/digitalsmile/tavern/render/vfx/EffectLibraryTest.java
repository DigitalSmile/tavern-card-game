package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.vfx.Layer.Burst;
import io.github.digitalsmile.tavern.render.vfx.Layer.Shake;
import io.github.digitalsmile.tavern.render.vfx.Layer.Track;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectLibraryTest {

    private static <T extends Layer> List<T> layers(Effect effect, Class<T> type) {
        return effect.layers().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private static boolean has(Effect effect, SurfaceKind kind) {
        return layers(effect, Track.class).stream().anyMatch(track -> track.kind() == kind);
    }

    @Test
    void everyClassIsAnEffectWithinTheDesignsBudget() {
        for (var kind : EffectClass.values()) {
            for (var flavor : Flavor.values()) {
                var effect = EffectLibrary.of(kind, flavor, false);
                assertEquals(kind, effect.kind());
                assertEquals(flavor, effect.flavor());
                assertFalse(effect.layers().isEmpty(), kind + " has layers");
                double end = effect.layers().stream().filter(layer -> !(layer instanceof Layer.Decal))
                        .mapToDouble(Layer::end).max().orElse(0);
                assertTrue(end <= 2.0, kind + " is over within 2 s, its marks aside: " + end);
                assertTrue(layers(effect, Layer.Light.class).size() <= 2, kind + ": at most two lights (6.5)");
                assertTrue(layers(effect, Layer.Ripple.class).size() <= 1, kind + ": at most one distortion layer");
                int particles = layers(effect, Burst.class).stream().mapToInt(burst -> burst.emitter().count()).sum();
                assertTrue(particles <= 2000, kind + ": at most 2,000 particles (design system 6.5)");
            }
        }
    }

    @Test
    void aLandingShakesTheTableByTheCardsColour() {
        var bronze = layers(EffectLibrary.of(EffectClass.DEPLOY, Flavor.PHYSICAL, false), Shake.class).getFirst();
        var gold = layers(EffectLibrary.of(EffectClass.DEPLOY, Flavor.PHYSICAL, true), Shake.class).getFirst();
        assertEquals(0.01f, bronze.amplitude(), "design system 6.2: bronze 0.01 wu");
        assertEquals(0.025f, gold.amplitude(), "gold 0.025 wu");
        assertTrue(has(EffectLibrary.of(EffectClass.DEPLOY, Flavor.PHYSICAL, true), SurfaceKind.SWEEP), "a gold card's foil swept");
        assertFalse(has(EffectLibrary.of(EffectClass.DEPLOY, Flavor.PHYSICAL, false), SurfaceKind.SWEEP));
    }

    @Test
    void eachClassHasItsSignatureLayers() {
        var damage = EffectLibrary.of(EffectClass.DAMAGE, Flavor.FROST, false);
        assertTrue(has(damage, SurfaceKind.FLASH) && has(damage, SurfaceKind.JOLT), "a hit flash and a jolt");
        assertEquals(Flavor.FROST.spark(), layers(damage, Burst.class).getFirst().emitter().colour(), "sparks in the flavor");
        assertTrue(has(EffectLibrary.of(EffectClass.BOOST, Flavor.NATURE, false), SurfaceKind.SWEEP));
        assertTrue(has(EffectLibrary.of(EffectClass.DESTROY, Flavor.FIRE, false), SurfaceKind.DISSOLVE));
        assertTrue(has(EffectLibrary.of(EffectClass.BANISH, Flavor.ARCANE, false), SurfaceKind.DISSOLVE));
        assertTrue(has(EffectLibrary.of(EffectClass.SPAWN, Flavor.PHYSICAL, false), SurfaceKind.MATERIALIZE));
        assertTrue(has(EffectLibrary.of(EffectClass.RESURRECT, Flavor.NATURE, false), SurfaceKind.MATERIALIZE));
        assertTrue(has(EffectLibrary.of(EffectClass.ORDER, Flavor.ARCANE, false), SurfaceKind.GLOW));
        var destroy = EffectLibrary.of(EffectClass.DESTROY, Flavor.FIRE, false);
        assertEquals(0.1, layers(destroy, Track.class).getFirst().at(), 1e-9, "a pause at zero first (design system 7)");
        var summon = EffectLibrary.of(EffectClass.SUMMON, Flavor.PHYSICAL, false);
        assertEquals(EffectLibrary.ARRIVAL, layers(summon, Burst.class).getFirst().at(), 1e-9, "met where it lands");
    }

    @Test
    void aLeadersAbilityFlaresPulsesTheVignetteAndSplitsTheColours() {
        var leader = EffectLibrary.of(EffectClass.LEADER, Flavor.ARCANE, false);
        assertTrue(has(leader, SurfaceKind.GLOW), "the leader card glows");
        assertEquals(1, layers(leader, Layer.Light.class).size(), "the flare's light");
        var impulses = layers(leader, Layer.Impulse.class);
        assertTrue(impulses.stream().anyMatch(impulse -> impulse.kind() == ImpulseKind.VIGNETTE), "the vignette pulse");
        assertTrue(impulses.stream().anyMatch(impulse -> impulse.kind() == ImpulseKind.CHROMATIC), "the chromatic impulse");
        assertTrue(leader.end() <= 1.2, "within dur-epic: " + leader.end());
        // ADR 0126: the card's own flash and glow stay faint and the light hangs well above it, so its art
        // is not washed out.
        assertTrue(layers(leader, Track.class).stream().allMatch(track -> track.strength() <= 0.3f),
                "the card only flashes at its rim and glows faintly");
        var light = layers(leader, Layer.Light.class).getFirst();
        assertTrue(light.colour().x() <= EffectLibrary.GOLD.x() * 0.5f && light.lift() >= 0.9f, "the flare's light");
    }

    @Test
    void theStatusesPlayInTheirOwnColours() {
        var shatter = EffectLibrary.of(EffectClass.SHIELD_BREAK, Flavor.PHYSICAL, false);
        assertTrue(has(shatter, SurfaceKind.FLASH), "it flashes");
        assertEquals(EffectLibrary.SHIELD_GOLD, layers(shatter, Burst.class).getFirst().emitter().colour(), "and shatters");
        assertTrue(has(EffectLibrary.of(EffectClass.SHIELD, Flavor.PHYSICAL, false), SurfaceKind.SWEEP));
        assertTrue(has(EffectLibrary.of(EffectClass.LOCK, Flavor.PHYSICAL, false), SurfaceKind.JOLT), "the chains snap");
        assertEquals(EffectLibrary.POISON_GREEN, layers(EffectLibrary.of(EffectClass.POISON, Flavor.POISON, false),
                Burst.class).getFirst().emitter().colour(), "bubbles");
        var bleeding = layers(EffectLibrary.of(EffectClass.BLEEDING, Flavor.BLOOD, false), Burst.class).getFirst().emitter();
        assertTrue(bleeding.gravity() > 0 && bleeding.opacity() > 0, "droplets fall and cover");
        assertTrue(has(EffectLibrary.of(EffectClass.VITALITY, Flavor.NATURE, false), SurfaceKind.GLOW), "a pulse");
        assertTrue(has(EffectLibrary.of(EffectClass.VEIL, Flavor.ARCANE, false), SurfaceKind.SWEEP));
    }

    @Test
    void aDestroyDissolvesInItsFlavorsLightAndFireInEmbers() {
        var poisoned = EffectLibrary.of(EffectClass.DESTROY, Flavor.POISON, false);
        assertEquals(Flavor.POISON.spark(), layers(poisoned, Track.class).getFirst().colour(), "a green dissolve");
        var burned = EffectLibrary.of(EffectClass.DESTROY, Flavor.FIRE, false);
        assertEquals(EffectLibrary.EMBER, layers(burned, Track.class).getFirst().colour());
    }

    @Test
    void onlyAGoldLandingSplitsTheColours() {
        assertEquals(1, layers(EffectLibrary.of(EffectClass.DEPLOY, Flavor.PHYSICAL, true), Layer.Impulse.class).size());
        assertTrue(layers(EffectLibrary.of(EffectClass.DEPLOY, Flavor.PHYSICAL, false), Layer.Impulse.class).isEmpty());
    }
}
