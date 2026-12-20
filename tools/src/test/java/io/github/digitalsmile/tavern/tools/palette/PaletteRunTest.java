package io.github.digitalsmile.tavern.tools.palette;

import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.render.token.ColorSource;
import io.github.digitalsmile.tavern.render.token.ColorToken;
import io.github.digitalsmile.tavern.render.token.ColorTokens;
import io.github.digitalsmile.tavern.tools.common.UsageException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaletteRunTest {

    private static final ColorTokens TOKENS = new ColorTokens(List.of(
            new ColorToken("gold-300", "gold", "#D8C078", ColorSource.MEASURED, "score", Optional.empty()),
            new ColorToken("frame-bronze", "card-frame", "#9A6B43", ColorSource.ESTIMATED, "bronze border", Optional.empty()),
            new ColorToken("ink-900", "core", "#0A0807", ColorSource.MEASURED, "backgrounds", Optional.empty())));

    @Test
    void measuresComparesAndWritesTheTokens(@TempDir Path dir) throws IOException {
        // Left half bronze-ish with one stray white pixel, right half the exact gold.
        var image = new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setColor(new Color(0x8A5F3B));
        g.fillRect(0, 0, 10, 10);
        g.setColor(new Color(0xD8C078));
        g.fillRect(10, 0, 10, 10);
        g.dispose();
        image.setRGB(2, 2, 0xFFFFFF);
        ImageIO.write(image, "png", dir.resolve("shot.png").toFile());
        var tokens = dir.resolve("colors.json");
        TOKENS.write(tokens);
        var samples = dir.resolve("samples.json");
        Files.writeString(samples, """
                {"schema": 1, "samples": [
                  {"token": "frame-bronze", "image": "shot.png", "regions": [[0, 0, 5, 5], [5, 5, 5, 5]], "note": "border"},
                  {"token": "gold-300", "image": "shot.png", "regions": [[12, 2, 4, 4]]}
                ]}""");
        var out = new ByteArrayOutputStream();

        int exit = new PaletteRun(new PaletteConfig(Optional.of(samples), Optional.empty(), tokens, true, 2.0,
                Optional.empty(), Optional.empty()), new PrintStream(out, true, StandardCharsets.UTF_8)).run();

        var log = out.toString(StandardCharsets.UTF_8);
        assertEquals(0, exit, log);
        assertTrue(log.contains("frame-bronze           E   #9A6B43  #8A5F3B"), log);
        assertTrue(log.contains("off"), log);
        assertTrue(log.contains("2 tokens measured, 1 off by more than 2.0"), log);
        var written = ColorTokens.read(tokens);
        var bronze = written.find("frame-bronze").orElseThrow();
        assertEquals("#8A5F3B", bronze.value(), "the stray pixel does not move the median");
        assertEquals(ColorSource.MEASURED, bronze.source());
        assertEquals(Optional.of("shot.png 0,0,5,5; 5,5,5,5"), bronze.sample());
        assertEquals("#D8C078", written.find("gold-300").orElseThrow().value());
        assertEquals(TOKENS.find("ink-900"), written.find("ink-900"), "unsampled tokens stay as they were");
    }

    @Test
    void aProbeListsTheClosestTokens(@TempDir Path dir) throws IOException {
        var image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setColor(new Color(0x0B0907));
        g.fillRect(0, 0, 4, 4);
        g.dispose();
        ImageIO.write(image, "png", dir.resolve("p.png").toFile());
        var tokens = dir.resolve("colors.json");
        TOKENS.write(tokens);
        var out = new ByteArrayOutputStream();
        new PaletteRun(new PaletteConfig(Optional.empty(), Optional.empty(), tokens, false, 2.0,
                Optional.of(dir.resolve("p.png")), Optional.of(new Rect(0, 0, 4, 4))),
                new PrintStream(out, true, StandardCharsets.UTF_8)).run();
        var log = out.toString(StandardCharsets.UTF_8);
        assertTrue(log.contains("median #0B0907"), log);
        assertTrue(log.lines().skip(1).findFirst().orElseThrow().contains("ink-900"), log);
    }

    @Test
    void unknownTokensBadRegionsAndMissingPictures(@TempDir Path dir) throws IOException {
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", dir.resolve("shot.png").toFile());
        var tokens = dir.resolve("colors.json");
        TOKENS.write(tokens);
        assertThrows(UsageException.class, () -> run(dir, tokens, "{\"token\": \"gold-999\", \"image\": \"shot.png\", \"regions\": [[0,0,1,1]]}"));
        assertThrows(UsageException.class, () -> run(dir, tokens, "{\"token\": \"gold-300\", \"image\": \"shot.png\", \"regions\": [[3,3,2,2]]}"));
        assertThrows(NoSuchFileException.class, () -> run(dir, tokens, "{\"token\": \"gold-300\", \"image\": \"none.png\", \"regions\": [[0,0,1,1]]}"));
    }

    private static void run(Path dir, Path tokens, String sample) throws IOException {
        var samples = dir.resolve("samples.json");
        Files.writeString(samples, "{\"schema\": 1, \"samples\": [" + sample + "]}");
        new PaletteRun(new PaletteConfig(Optional.of(samples), Optional.empty(), tokens, false, 2.0, Optional.empty(),
                Optional.empty()), new PrintStream(new ByteArrayOutputStream())).run();
    }
}
