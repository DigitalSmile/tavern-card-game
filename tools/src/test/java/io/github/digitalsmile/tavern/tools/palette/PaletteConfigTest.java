package io.github.digitalsmile.tavern.tools.palette;

import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.tools.common.UsageException;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaletteConfigTest {

    @Test
    void samplesWithDefaults() {
        var config = PaletteConfig.fromArgs(List.of("--samples", "/ref/samples.json"));
        assertEquals(PaletteConfig.TOKENS, config.tokens());
        assertEquals(2.0, config.threshold());
        assertEquals(Path.of("/ref"), config.imageRoot(), "pictures sit next to the samples file");
        assertEquals(Path.of("/pics"), PaletteConfig.fromArgs(List.of("--samples", "/ref/s.json", "--images", "/pics")).imageRoot());
        assertTrue(PaletteConfig.fromArgs(List.of("--samples", "s.json", "--write")).write());
    }

    @Test
    void aProbeNeedsARegion() {
        var probe = PaletteConfig.fromArgs(List.of("--probe", "shot.png", "--region", "1,2,3,4"));
        assertEquals(Optional.of(new Rect(1, 2, 3, 4)), probe.region());
        assertThrows(UsageException.class, () -> PaletteConfig.fromArgs(List.of("--probe", "shot.png")));
        assertThrows(UsageException.class, () -> PaletteConfig.fromArgs(List.of("--probe", "shot.png", "--region", "1,2")));
        assertThrows(UsageException.class, () -> PaletteConfig.fromArgs(List.of("--probe", "s.png", "--region", "1,2,3,4", "--write")));
    }

    @Test
    void exactlyOneMode() {
        assertThrows(UsageException.class, () -> PaletteConfig.fromArgs(List.of()));
        assertThrows(UsageException.class, () -> PaletteConfig.fromArgs(List.of("--samples", "s.json", "--probe", "p.png",
                "--region", "1,2,3,4")));
        assertThrows(UsageException.class, () -> PaletteConfig.fromArgs(List.of("--samples", "s.json", "--threshold", "0")));
        assertThrows(UsageException.class, () -> PaletteConfig.fromArgs(List.of("--samples", "s.json", "--threshold", "x")));
    }
}
