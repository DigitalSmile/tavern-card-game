package io.github.digitalsmile.tavern.tools.cues.check;

import io.github.digitalsmile.tavern.audio.cue.Bus;
import io.github.digitalsmile.tavern.audio.cue.CueMap;
import io.github.digitalsmile.tavern.audio.cue.CueSlot;
import io.github.digitalsmile.tavern.tools.cues.catalog.ExpectedCue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CueCheckTest {

    private static final List<ExpectedCue> EXPECTED = List.of(
            new ExpectedCue("card.hover", Bus.UI),
            new ExpectedCue("card.land.gold", Bus.SFX),
            new ExpectedCue("pass", Bus.SFX),
            new ExpectedCue("music.menu", Bus.MUSIC));

    @Test
    void findsEveryKindOfProblem(@TempDir Path pack) throws IOException {
        touch(pack, "ui/hover-1.ogg", "sfx/land-gold-1.wav", "sfx/spare.flac", "LICENSE.txt");
        var map = new CueMap(List.of(
                new CueSlot("card.hover", Bus.UI, 4, false, List.of("ui/hover-1.ogg")),
                new CueSlot("card.land.gold", Bus.UI, 3, false, List.of("sfx/land-gold-1.wav", "sfx/land-gold-2.wav")),
                new CueSlot("pass", Bus.SFX, 1, false, List.of()),
                new CueSlot("explosion", Bus.SFX, 1, false, List.of())), List.of());

        var report = CueCheck.check(map, EXPECTED, pack);

        assertEquals(List.of("music.menu"), report.absent());
        assertEquals(List.of("explosion"), report.unknown());
        assertEquals(Map.of("card.land.gold", Bus.UI), report.wrongBus());
        assertEquals(Map.of("card.land.gold", List.of("sfx/land-gold-2.wav")), report.missingFiles());
        assertEquals(List.of("pass", "explosion"), report.unmapped());
        assertEquals(Map.of("card.hover", 1, "card.land.gold", 2), report.fewVariants());
        assertEquals(List.of("sfx/spare.flac"), report.unusedFiles(), "audio only; the licence is not unused audio");
        assertTrue(report.packFound());
        assertTrue(report.hasErrors());
    }

    @Test
    void aDraftWithoutFilesOrPackHasNoErrors(@TempDir Path dir) throws IOException {
        var map = new CueMap(EXPECTED.stream().map(c -> new CueSlot(c.id(), c.bus(), 1, false, List.of())).toList(),
                List.of());
        var report = CueCheck.check(map, EXPECTED, dir.resolve("absent"));
        assertFalse(report.hasErrors());
        assertFalse(report.packFound());
        assertEquals(4, report.unmapped().size());
        assertEquals(List.of(), report.unusedFiles());
    }

    private static void touch(Path root, String... files) throws IOException {
        for (var file : files) {
            var path = root.resolve(file);
            Files.createDirectories(path.getParent());
            Files.writeString(path, "x");
        }
    }
}
