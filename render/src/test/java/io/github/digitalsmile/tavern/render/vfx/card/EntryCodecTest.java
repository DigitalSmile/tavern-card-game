package io.github.digitalsmile.tavern.render.vfx.card;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Anchor;
import io.github.digitalsmile.tavern.render.vfx.DecalKind;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.ImpulseKind;
import io.github.digitalsmile.tavern.render.vfx.Layer;
import io.github.digitalsmile.tavern.render.vfx.RibbonKind;
import io.github.digitalsmile.tavern.render.vfx.SurfaceKind;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntryCodecTest {

    private static CardEntry read(String json) {
        return EntryCodec.read(JsonReader.parse(json).asObject());
    }

    private static Layer layer(String json) {
        return EntryCodec.layer(JsonReader.parse(json).asObject());
    }

    @Test
    void anEntryHasItsMomentsCoverageAndChanges() {
        var entry = read("""
                {"card": 7, "name": "Seven", "moments": {
                  "deploy": {"coverage": "class"},
                  "order": {"coverage": "own", "class": "DAMAGE", "flavor": "blood", "capture": "cap-1",
                            "drop": ["light", "shake"],
                            "layers": [{"type": "shake", "amplitude": 0.01, "duration": 0.2}]},
                  "tick": {"coverage": "todo"}}}""");
        assertEquals(7, entry.card());
        assertEquals("Seven", entry.name());
        assertEquals(MomentEntry.CLASS, entry.moment(CardMoment.DEPLOY).orElseThrow());
        assertEquals(MomentEntry.TODO, entry.moment(CardMoment.TICK).orElseThrow());
        var order = entry.moment(CardMoment.ORDER).orElseThrow();
        assertEquals(Coverage.OWN, order.coverage());
        assertEquals(Optional.of(EffectClass.DAMAGE), order.base());
        assertEquals(Optional.of(Flavor.BLOOD), order.flavor());
        assertEquals(Optional.of("cap-1"), order.capture());
        assertEquals(Set.of(LayerKind.LIGHT, LayerKind.SHAKE), order.drop());
        assertEquals(new Layer.Shake(0.01f, 0, 0.2f), order.layers().getFirst());
        assertTrue(entry.moment(CardMoment.LEADER).isEmpty());
    }

    @Test
    void everyLayerKindReads() {
        var burst = assertInstanceOf(Layer.Burst.class, layer("""
                {"type": "burst", "emitter": "motes", "colour": [1, 2, 3], "count": 9, "life": [0.5, 1],
                 "lift": 0.1, "at": 0.2, "anchor": "source"}"""));
        assertEquals(9, burst.emitter().count());
        assertEquals(new Vec3(1, 2, 3), burst.emitter().colour());
        assertEquals(Anchor.SOURCE, burst.anchor());
        assertEquals(0.2, burst.at(), 1e-6);
        var track = assertInstanceOf(Layer.Track.class, layer("""
                {"type": "track", "kind": "sweep", "colour": [1, 1, 1], "duration": 0.3}"""));
        assertEquals(SurfaceKind.SWEEP, track.kind());
        assertEquals(1, track.strength(), "full by default");
        assertEquals(Anchor.TARGET, track.anchor());
        var light = assertInstanceOf(Layer.Light.class, layer("""
                {"type": "light", "colour": [1, 0, 0], "radius": 2, "duration": 0.5}"""));
        assertEquals(2, light.radius());
        assertEquals(RibbonKind.TRAIL, assertInstanceOf(Layer.Ribbon.class, layer("""
                {"type": "ribbon", "kind": "trail", "colour": [1, 1, 1], "width": 0.1, "duration": 0.4}""")).kind());
        assertEquals(DecalKind.DUST_RING, assertInstanceOf(Layer.Decal.class, layer("""
                {"type": "decal", "kind": "dust-ring", "size": 1.2, "life": 2}""")).kind());
        assertEquals(1.5f, assertInstanceOf(Layer.Ripple.class, layer("""
                {"type": "ripple", "strength": 0.01, "radius": 1.5, "duration": 0.4}""")).radius());
        assertEquals(ImpulseKind.CHROMATIC, assertInstanceOf(Layer.Impulse.class, layer("""
                {"type": "impulse", "kind": "chromatic", "strength": 0.004, "duration": 0.3}""")).kind());
        for (var emitter : new String[]{"sparks", "ring", "shards", "droplets"}) {
            assertInstanceOf(Layer.Burst.class, layer("{\"type\": \"burst\", \"emitter\": \"" + emitter
                    + "\", \"colour\": [1, 1, 1], \"count\": 5}"), emitter);
        }
        for (var emitter : new String[]{"embers", "ash"}) {
            assertInstanceOf(Layer.Burst.class, layer("{\"type\": \"burst\", \"emitter\": \"" + emitter + "\", \"count\": 5}"));
        }
        assertInstanceOf(Layer.Burst.class, layer("{\"type\": \"burst\", \"emitter\": \"deploy-dust\"}"));
        assertInstanceOf(Layer.Burst.class, layer("{\"type\": \"burst\", \"emitter\": \"light-dust\"}"));
    }

    @Test
    void mistakesAreRefusedNotIgnored() {
        assertThrows(JsonException.class, () -> layer("{\"type\": \"shake\", \"amplitud\": 0.01, \"duration\": 0.2}"),
                "a misspelt member");
        assertThrows(JsonException.class, () -> layer("{\"type\": \"burst\", \"emitter\": \"fireworks\", \"count\": 5}"));
        assertThrows(JsonException.class, () -> layer("{\"type\": \"track\", \"kind\": \"glow\", \"colour\": [1, 1], \"duration\": 1}"));
        assertThrows(IllegalArgumentException.class, () -> layer("{\"type\": \"smoke\"}"));
        assertThrows(JsonException.class, () -> read("""
                {"card": 1, "moments": {"deploy": {"coverage": "own"}}}"""), "an own effect that changes nothing");
        assertThrows(JsonException.class, () -> read("""
                {"card": 1, "moments": {"deploy": {"coverage": "class", "flavor": "FIRE"}}}"""), "a class entry is plain");
        assertThrows(JsonException.class, () -> read("""
                {"card": 1, "moments": {"turn": {"coverage": "class"}}}"""), "no such moment");
        assertThrows(JsonException.class, () -> read("""
                {"card": 1, "moments": {}}"""), "no moment at all");
    }
}
