package io.github.digitalsmile.tavern.tools.atlas;

import io.github.digitalsmile.tavern.faces.atlas.AtlasKind;
import io.github.digitalsmile.tavern.faces.atlas.AtlasManifest;
import io.github.digitalsmile.tavern.faces.atlas.BakedPiece;
import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.faces.layout.FrameKeys;
import io.github.digitalsmile.tavern.tools.atlas.catalog.FrameCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtlasBakeTest {

    private static final int W = FrameKeys.CARD_WIDTH;
    private static final int H = FrameKeys.CARD_HEIGHT;

    @Test
    void bakesASmallFrameSetIntoPagesManifestAndPreview(@TempDir Path dump) throws IOException {
        var max = dump.resolve("ui/img/assets/max");
        Pictures.write(Pictures.frame(W, H, 40, Pictures.RED), max.resolve("other/border_gold.png"));
        Pictures.write(Pictures.with(W, H, Pictures.GREEN, new Rect(9, 19, 317, 317)), max.resolve("banner/default_neutral.png"));
        Pictures.write(Pictures.with(W, H, Pictures.BLUE, new Rect(123, 88, 91, 171)), max.resolve("number/power_05.png"));
        Pictures.write(Pictures.with(1024, 1533, Pictures.RED, new Rect(0, 0, 1024, 1533)), dump.resolve("cardbacks/neutral.png"));
        Pictures.write(Pictures.with(115, 115, Pictures.GREEN, new Rect(10, 10, 95, 95)),
                dump.resolve("ui/img/icon/search/set/black/starter.png"));
        var out = dump.resolve("atlas");
        var log = new ByteArrayOutputStream();

        int exit = new AtlasBake(new AtlasConfig(dump, out, 4096, 2), new PrintStream(log, true, StandardCharsets.UTF_8)).run();

        assertEquals(0, exit);
        var manifest = AtlasManifest.read(out.resolve(AtlasBake.MANIFEST));
        assertEquals(5, manifest.sprites().size());
        assertEquals(FrameCatalog.fixed().size() - 4, manifest.missing().size());
        assertEquals(4, manifest.sprite("border.gold").orElseThrow().pieces().size());
        assertEquals(Optional.of(new Rect(9, 19, 317, 317)),
                manifest.sprite("banner.neutral").orElseThrow().pieces().getFirst().card());
        assertEquals(Optional.of(new Rect(0, 0, W, H)), manifest.sprite("back.neutral").orElseThrow().pieces().getFirst().card());
        for (var atlas : AtlasKind.values()) {
            var pages = manifest.pages(atlas);
            assertEquals(1, pages.size(), atlas.toString());
            var image = ImageIO.read(out.resolve(pages.getFirst().file()).toFile());
            assertEquals(pages.getFirst().width(), image.getWidth());
        }
        var page = ImageIO.read(out.resolve("numbers-0.png").toFile());
        BakedPiece five = manifest.sprite("power.5").orElseThrow().pieces().getFirst();
        assertEquals(Pictures.BLUE, page.getRGB(five.rect().x(), five.rect().y()));
        assertTrue(Files.isRegularFile(out.resolve(AtlasBake.PREVIEW)));
        try (var files = Files.list(out)) {
            assertFalse(files.anyMatch(f -> f.toString().endsWith(".part")));
        }
        var report = log.toString(StandardCharsets.UTF_8);
        assertTrue(report.contains("frame"), report);
        assertTrue(report.contains("Missing from the dump: " + manifest.missing().size()), report);
    }

    @Test
    void anEmptyDumpIsAnError(@TempDir Path dump) {
        var bake = new AtlasBake(new AtlasConfig(dump, dump.resolve("atlas"), 4096, 2), new PrintStream(new ByteArrayOutputStream()));
        var error = assertThrows(IOException.class, bake::run);
        assertTrue(error.getMessage().contains("tavern-tools grab"), error.getMessage());
        assertFalse(Files.exists(dump.resolve("atlas")), "nothing is written");
    }
}
