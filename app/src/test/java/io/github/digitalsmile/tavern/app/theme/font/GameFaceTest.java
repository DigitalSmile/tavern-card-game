package io.github.digitalsmile.tavern.app.theme.font;

import dev.goldberry.assets.BundledFont.Style;
import dev.goldberry.text.font.Font;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.panel.CloseCross;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The game's faces (ADR 0132): all five among the resources, licence beside them, and every
/// character the game's texts and buttons write drawn by each of them, not as `.notdef`.
class GameFaceTest {

    @Test
    void theFiveFacesAndTheirLicenceAreAmongTheResources() throws IOException {
        assertEquals(5, GameFace.ALL.size());
        assertTrue(GameFace.missing().isEmpty(), "missing: " + GameFace.missing());
        assertNotNull(GameFace.class.getResource("OFL.txt"), "the licence ships with them");
        assertEquals(5, GameFace.sources().size());
        assertEquals(2, GameFace.ALL.stream().map(GameFace::family).distinct().count());
        assertEquals(1, GameFace.ALL.stream().filter(face -> face.style() == Style.ITALIC).count());
        for (var face : GameFace.ALL) {
            try (InputStream in = GameFace.class.getResourceAsStream(face.file())) {
                assertNotNull(in, face.toString());
                var head = in.readNBytes(4);
                assertEquals(0x00010000, (head[0] & 0xFF) << 24 | (head[1] & 0xFF) << 16 | (head[2] & 0xFF) << 8
                        | head[3] & 0xFF, face + " is a TrueType file");
            }
        }
    }

    @Test
    void everyCharacterOfTheTextsAndButtonsIsInEveryFace() throws IOException {
        var characters = new TreeSet<Integer>();
        for (var language : Language.values()) {
            var texts = new Properties();
            try (var in = Language.class.getResourceAsStream("texts_" + language.code() + ".properties")) {
                assertNotNull(in, language.code());
                texts.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            texts.values().forEach(value -> value.toString().codePoints().forEach(characters::add));
        }
        ("◀▶" + CloseCross.GLYPH + "0123456789").codePoints().forEach(characters::add);
        characters.removeIf(Character::isWhitespace);
        for (var face : GameFace.ALL) {
            byte[] bytes;
            try (InputStream in = GameFace.class.getResourceAsStream(face.file())) {
                assertNotNull(in, face.toString());
                bytes = in.readAllBytes();
            }
            try (var font = Font.of(bytes, 16)) {
                var lacking = characters.stream().filter(point -> {
                    var run = font.shape(Character.toString(point));
                    return run.isEmpty() || run.glyphId(0) == 0;
                }).map(Character::toString).collect(Collectors.joining());
                assertTrue(lacking.isEmpty(), face + " lacks " + lacking);
            }
        }
    }
}
