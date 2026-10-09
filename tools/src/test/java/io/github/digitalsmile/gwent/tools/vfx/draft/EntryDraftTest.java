package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.render.vfx.EffectClass;
import io.github.digitalsmile.gwent.render.vfx.Flavor;
import io.github.digitalsmile.gwent.render.vfx.Layer;
import io.github.digitalsmile.gwent.render.vfx.card.CardMoment;
import io.github.digitalsmile.gwent.render.vfx.card.Coverage;
import io.github.digitalsmile.gwent.render.vfx.card.EntryCodec;
import io.github.digitalsmile.gwent.render.vfx.card.LayerKind;
import io.github.digitalsmile.gwent.render.vfx.card.MomentEntry;
import io.github.digitalsmile.gwent.rules.card.Faction;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntryDraftTest {

    /// The classes an own moment may extend at each scale: a unit landing or a card resolving, an
    /// Order, a Deathwish, a tick; a leader's ability.
    private static final Map<Scale, List<EffectClass>> CLASSES = Map.of(
            Scale.BRONZE, List.of(EffectClass.DEPLOY, EffectClass.CAST, EffectClass.ORDER, EffectClass.DEATHWISH, EffectClass.TICK),
            Scale.GOLD, List.of(EffectClass.DEPLOY, EffectClass.CAST, EffectClass.ORDER, EffectClass.DEATHWISH, EffectClass.TICK),
            Scale.LEADER, List.of(EffectClass.LEADER));

    @Test
    void everyMotifReadsBackAndKeepsToItsBudgetAtEveryScaleInEveryFaction() {
        for (var motif : Motif.values()) {
            for (var faction : Faction.values()) {
                for (var scale : CLASSES.keySet()) {
                    var palette = Palette.of(faction);
                    var draft = new EntryDraft(7, "Card \"7\"", Map.of(CardMoment.DEPLOY, Optional.of(motif)), scale, palette);
                    var entry = EntryCodec.read(JsonReader.parse(draft.json()).asObject());
                    assertEquals("Card \"7\"", entry.name());
                    var moment = entry.moment(CardMoment.DEPLOY).orElseThrow();
                    assertEquals(Coverage.OWN, moment.coverage());
                    for (var kind : CLASSES.get(scale)) {
                        var effect = moment.effect(kind, palette.flavor(), scale != Scale.BRONZE, false);
                        assertEquals(List.of(), scale.budget().check(effect), motif + " " + scale + " " + kind + " " + faction);
                    }
                }
            }
        }
    }

    @Test
    void aStatusOrHazardFlavorIsWrittenOnlyWhenItIsNotTheFactions() {
        var bleed = new EntryDraft(7, "a", Map.of(CardMoment.DEPLOY, Optional.of(Motif.BLEED)), Scale.GOLD,
                Palette.of(Faction.SKELLIGE));
        assertEquals(Optional.of(Flavor.BLOOD), read(bleed).flavor());
        var monsters = new EntryDraft(7, "a", Map.of(CardMoment.DEPLOY, Optional.of(Motif.BLEED)), Scale.GOLD,
                Palette.of(Faction.MONSTERS));
        assertEquals(Optional.empty(), read(monsters).flavor(), "blood is the Monsters' own");
    }

    @Test
    void fogDropsTheLightAndAddsNone() {
        var fog = read(new EntryDraft(7, "a", Map.of(CardMoment.DEPLOY, Optional.of(Motif.FOG)), Scale.GOLD,
                Palette.of(Faction.NILFGAARD)));
        assertTrue(fog.drop().contains(LayerKind.LIGHT));
        assertFalse(fog.layers().stream().anyMatch(Layer.Light.class::isInstance));
    }

    @Test
    void classMomentsAreWrittenAsTheClassAndALeaderGetsALightAndASweep() {
        var draft = new EntryDraft(7, "a", Map.of(CardMoment.ORDER, Optional.empty(), CardMoment.DEPLOY,
                Optional.of(Motif.STRIKE)), Scale.BRONZE, Palette.of(Faction.MONSTERS));
        var entry = EntryCodec.read(JsonReader.parse(draft.json()).asObject());
        assertEquals(Coverage.CLASS, entry.moment(CardMoment.ORDER).orElseThrow().coverage());
        assertTrue(draft.json().indexOf("\"deploy\"") < draft.json().indexOf("\"order\""), "moments in order");
        assertEquals("7.json", draft.file());
        var leader = Motif.BOOST.layers(Scale.LEADER, Palette.of(Faction.SCOIATAEL));
        assertTrue(leader.stream().anyMatch(DraftLayer.Light.class::isInstance));
        assertTrue(leader.stream().anyMatch(layer -> layer instanceof DraftLayer.Track(var kind, _, _, _, _) && kind.equals("sweep")));
        assertFalse(Motif.BOOST.layers(Scale.BRONZE, Palette.of(Faction.SCOIATAEL)).stream()
                .anyMatch(DraftLayer.Light.class::isInstance), "a bronze card adds no light");
    }

    @Test
    void numbersAreWrittenShort() {
        assertEquals("0.05", DraftLayer.number(0.05f));
        assertEquals("1", DraftLayer.number(1f));
        assertEquals("[2.2, 1.8, 0.9]", DraftLayer.rgb(Motif.GOLD));
    }

    private static MomentEntry read(EntryDraft draft) {
        return EntryCodec.read(JsonReader.parse(draft.json()).asObject()).moment(CardMoment.DEPLOY).orElseThrow();
    }
}
