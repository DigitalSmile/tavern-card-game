package io.github.digitalsmile.tavern.render.token;

import io.github.digitalsmile.tavern.json.io.JsonReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ColorTokensTest {

    @Test
    void theBundledTokensAreTheDesignSystemTable() {
        var tokens = ColorTokens.bundled();
        assertEquals(81, tokens.tokens().size());
        assertEquals(65, tokens.tokens().stream().filter(t -> t.source() == ColorSource.MEASURED).count());
        assertEquals("#D8C078", tokens.find("gold-300").orElseThrow().value());
        assertEquals("#58170D", tokens.find("monsters-plate").orElseThrow().value());
        assertEquals(ColorSource.ESTIMATED, tokens.find("frame-bronze").orElseThrow().source());
        assertEquals("ink-900", tokens.tokens().getFirst().name(), "table order");
    }

    @Test
    void readsWhatItWritesAndReplacesByName(@TempDir Path dir) throws IOException {
        var tokens = new ColorTokens(List.of(
                new ColorToken("a", "core", "#010203", ColorSource.MEASURED, "x", Optional.of("p.png 1,1,1,1")),
                new ColorToken("b", "core", "#040506", ColorSource.ESTIMATED, "y", Optional.empty())));
        var file = dir.resolve("colors.json");
        tokens.write(file);
        assertEquals(tokens, ColorTokens.read(file));
        var replaced = tokens.with(tokens.find("b").orElseThrow().measured(0x070809, "q.png 0,0,2,2"));
        assertEquals(List.of("a", "b"), replaced.tokens().stream().map(ColorToken::name).toList());
        assertEquals("#070809", replaced.find("b").orElseThrow().value());
        assertThrows(IllegalArgumentException.class,
                () -> tokens.with(new ColorToken("c", "core", "#000000", ColorSource.MEASURED, "", Optional.empty())));
    }

    @Test
    void rejectsDuplicatesAndOtherSchemas() {
        var token = new ColorToken("a", "core", "#000000", ColorSource.MEASURED, "", Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> new ColorTokens(List.of(token, token)));
        assertThrows(IllegalArgumentException.class,
                () -> ColorTokens.parse(JsonReader.parse("{\"schema\": 2, \"tokens\": {}}").asObject()));
    }
}
