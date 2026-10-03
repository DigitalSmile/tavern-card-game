package io.github.digitalsmile.gwent.cards.strings;

import io.github.digitalsmile.gwent.json.io.JsonReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StringTableTest {

    @Test
    void loadsLocaleFileAndFallsBackPerCard(@TempDir Path cardData) throws Exception {
        Files.createDirectories(cardData.resolve("strings"));
        Files.writeString(cardData.resolve("strings/ru.json"), """
                {"1001": {"name": "Карта", "category": "Солдат", "ability": "Размещение", "abilityHtml": "",
                          "keywordHtml": "", "flavor": "…"}}
                """);
        var english = StringTable.parse("en", JsonReader.parse("""
                {"1001": {"name": "Card"}, "1002": {"name": "Other", "ability": "Deploy: x"}}
                """).asObject());

        var russian = StringTable.load(cardData, "ru");

        assertEquals("ru", russian.locale());
        assertEquals("Карта", russian.get(1001, english).name());
        assertEquals("Other", russian.get(1002, english).name());
        assertEquals("", english.get(1001, english).flavor());
        assertEquals(CardStrings.EMPTY, russian.get(7, english));
        assertTrue(russian.find(1002).isEmpty());
    }
}
