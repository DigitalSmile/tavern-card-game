package io.github.digitalsmile.tavern.audio.cue;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CueSlotTest {

    @Test
    void mappedWithAFileAndImmutable() {
        var files = new ArrayList<>(List.of("sfx/land-gold-1.ogg"));
        var slot = new CueSlot("card.land.gold", Bus.SFX, 3, false, files);
        files.clear();
        assertTrue(slot.mapped());
        assertEquals(1, slot.files().size());
        assertFalse(new CueSlot("pass", Bus.SFX, 1, false, List.of()).mapped());
    }

    @Test
    void rejectsBlankIdsAndNegativeVariants() {
        assertThrows(IllegalArgumentException.class, () -> new CueSlot(" ", Bus.UI, 0, false, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new CueSlot("ui.tab", Bus.UI, -1, false, List.of()));
    }
}
