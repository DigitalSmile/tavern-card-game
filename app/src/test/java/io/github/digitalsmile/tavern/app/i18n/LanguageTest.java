package io.github.digitalsmile.tavern.app.i18n;

import io.github.digitalsmile.tavern.cards.data.CardData;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class LanguageTest {

    @Test
    void languagesParseByTheirDumpCode() {
        assertEquals(Language.ENGLISH, Language.parse("en"));
        assertEquals(Language.RUSSIAN, Language.parse(" RU "));
        assertThrows(IllegalArgumentException.class, () -> Language.parse("de"));
        assertEquals("Русский", Language.RUSSIAN.endonym());
        assertEquals(Locale.forLanguageTag("ru"), Language.RUSSIAN.locale());
    }

    @Test
    void cardNamesComeFromTheDumpInTheLanguage() {
        var data = CardData.standard();
        // Ciri (112101): the base set's neutral gold.
        assertEquals("Ciri", CardNames.english(data).name().apply(112101));
        var russian = CardNames.of(data, Language.RUSSIAN);
        assertEquals("Цири", russian.name().apply(112101));
        assertTrue(russian.ability().apply(112101).startsWith("Размещение:"), russian.ability().apply(112101));
        assertEquals("#1", russian.name().apply(1), "a card the dump lacks");
    }
}
