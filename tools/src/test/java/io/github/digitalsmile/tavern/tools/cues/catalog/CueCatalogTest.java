package io.github.digitalsmile.tavern.tools.cues.catalog;

import io.github.digitalsmile.tavern.audio.cue.Bus;
import io.github.digitalsmile.tavern.audio.cue.CueMap;
import io.github.digitalsmile.tavern.audio.cue.CueSlot;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CueCatalogTest {

    @Test
    void idsAreUniqueAndExpandTheRulesEnums() {
        var ids = new HashSet<String>();
        CueCatalog.expected().forEach(cue -> assertTrue(ids.add(cue.id()), "duplicate " + cue.id()));
        for (var status : Status.values()) {
            assertTrue(ids.contains("status." + status.name().toLowerCase(Locale.ROOT)), status.toString());
        }
        for (var effect : RowEffect.values()) {
            var key = effect.name().toLowerCase(Locale.ROOT);
            assertTrue(ids.contains("row." + key + ".start") && ids.contains("row." + key + ".loop"), key);
        }
        assertTrue(ids.contains("status.bleeding"));
        assertTrue(ids.contains("hit.nature"));
        assertTrue(ids.contains("music.final-round"));
        assertFalse(ids.contains("leader.neutral"), "Neutral has no leaders, board or theme");
        assertEquals(5, CueCatalog.boardFactions().size());
        assertFalse(CueCatalog.boardFactions().contains(Faction.NEUTRAL));
    }

    @Test
    void theBundledMapListsExactlyTheCatalogueOnTheSameBuses() {
        var map = CueMap.bundled();
        var expected = CueCatalog.expected();
        assertEquals(expected.stream().map(ExpectedCue::id).toList(), map.slots().stream().map(CueSlot::id).toList());
        for (var cue : expected) {
            assertEquals(cue.bus(), map.slot(cue.id()).orElseThrow().bus(), cue.id());
        }
    }

    @Test
    void loopsAreTheBedsMusicAndAmbience() {
        for (var slot : CueMap.bundled().slots()) {
            boolean bed = slot.id().endsWith(".loop") || slot.bus() == Bus.MUSIC || slot.bus() == Bus.AMBIENCE;
            assertEquals(bed, slot.loop(), slot.id());
        }
    }
}
