package io.github.digitalsmile.tavern.cards.strings;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.strings.KeywordGlossary.Keyword;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class KeywordGlossaryTest {

    @Test
    void anAbilitysKeywordsAreItsMarkupsClassesInOrder() {
        var html = "<span class=\"keyword order\">Order</span> (<span class=\"keyword melee\">Melee</span>): "
                + "<span class=\"keyword drain\">Drain</span> a unit. <span class=\"keyword Order\">Order</span>";
        assertEquals(List.of("order", "melee", "drain"), KeywordGlossary.keys(html));
        assertEquals(List.of(), KeywordGlossary.keys(null));
    }

    @Test
    void explanationsAreOnePerLineTitleUpToTheColon() {
        var html = "<span class=\"keyword\">Order:</span> An ability triggered manually.\n "
                + "<b><span class=\"keyword\">Истощить</span></b>: нанести урон &amp; усилить.\n\n plain words";
        assertEquals(List.of(new Keyword("Order", "An ability triggered manually."),
                new Keyword("Истощить", "нанести урон & усилить."), new Keyword("", "plain words")),
                KeywordGlossary.parse(html));
        assertEquals("a \"b\" <c>", KeywordGlossary.plain("<i>a</i>  &quot;b&quot; &lt;c&gt;"));
    }

    @Test
    void theDumpExplainsTheStatusesInBothLanguages() {
        var data = CardData.standard();
        var english = data.glossary("en");
        assertEquals(Optional.of("Shield"), english.find("shield").map(Keyword::title));
        assertTrue(english.find("vitality").orElseThrow().text().contains("boosts"), english.find("vitality").toString());
        for (var key : List.of("lock", "poison", "veil", "doomed", "zeal", "resilient", "spying", "bleeding", "timer")) {
            assertTrue(english.find(key).isPresent(), key);
        }
        var russian = data.glossary("ru");
        assertFalse(russian.find("shield").orElseThrow().title().isEmpty());
        assertTrue(russian.find("shield").orElseThrow().text().chars().anyMatch(c -> c >= 'а' && c <= 'я'));
        assertTrue(data.glossary("xx").find("shield").isEmpty());
        assertEquals(new KeywordGlossary("en", Map.of()).entries(), Map.of());
    }
}
