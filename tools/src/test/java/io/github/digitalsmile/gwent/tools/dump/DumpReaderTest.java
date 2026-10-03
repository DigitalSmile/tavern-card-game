package io.github.digitalsmile.gwent.tools.dump;

import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DumpReaderTest {

    @Test
    void readsVersionCardsAttributesAndTexts() throws Exception {
        var dump = DumpReader.read(fixture());

        assertEquals("14.4.0", dump.gameVersion());
        assertEquals(6, dump.cards().size());
        var card = dump.card(1001).orElseThrow();
        assertEquals(501, card.artId());
        assertEquals(701, card.audioId());
        assertEquals("Nilfgaard", card.attributes().faction());
        assertEquals(6, card.attributes().power());
        assertEquals(9, card.attributes().provision());
        assertEquals(List.of(1003), card.attributes().related());
        assertEquals("EN Card 1001", card.text("en").orElseThrow().name());
        assertEquals("RU flavor 1001", card.text("ru").orElseThrow().flavor());
        assertTrue(card.text("jp").isEmpty());
        assertEquals(1001, card.raw().object("id").integer("card"));
    }

    @Test
    void relatedListToleratesBlanksAndSpaces() {
        assertEquals(List.of(112404, 112403), DumpReader.related("112404, 112403"));
        assertEquals(List.of(), DumpReader.related(""));
        assertEquals(List.of(7), DumpReader.related(" 7 ,"));
    }

    @Test
    void namesTheBrokenRecord() {
        var broken = JsonReader.parse("{\"response\": {\"0\": {\"attributes\": {}}}}");

        var error = assertThrows(JsonException.class, () -> DumpReader.parse(broken));
        assertTrue(error.getMessage().startsWith("dump record '0'"), error.getMessage());
    }

    private static Path fixture() throws URISyntaxException {
        return Path.of(DumpReaderTest.class.getResource("/fixtures/data.json").toURI());
    }
}
