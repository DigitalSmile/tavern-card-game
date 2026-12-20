package io.github.digitalsmile.tavern.tools.grabber.page;

import io.github.digitalsmile.tavern.tools.grabber.FakeTavernSite;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardPageParserTest {

    private static final URI PAGE_URL = URI.create("https://cards.example/ru/card/1001");

    @Test
    void extractsAttributesTextsVoiceLinesAndStylesheets() {
        var page = CardPageParser.parse(FakeTavernSite.page(1001, "ru"), PAGE_URL, "ru");

        assertEquals("ru", page.locale());
        assertEquals("14.9.0", page.gameVersion());
        assertEquals("1001", page.attributes().get("id"));
        assertEquals("501j", page.attributes().get("artid"));
        assertEquals("7", page.attributes().get("power"));
        assertEquals("RU Card 1001", page.name());
        assertEquals("Soldier, Officer", page.category());
        assertEquals("Deploy: Damage a unit by 3.\nThen boost self by 1.", page.ability());
        assertTrue(page.abilityHtml().startsWith("<span class=\"keyword deploy\">Deploy</span>"));
        assertEquals(List.of("Deploy: Trigger this ability when played."), page.keywords());
        assertEquals("RU flavor.", page.flavor());
        assertEquals(List.of(URI.create("https://cards.example/ss/site.css")), page.stylesheets());

        assertEquals(2, page.voiceLines().size());
        var line = page.voiceLines().getFirst();
        assertEquals("HERO_A_0001", line.lineId());
        assertEquals("ru", line.locale());
        assertEquals(URI.create("https://cards.example/audio/card/current/ru/HERO_A_0001.mp3"), line.url());
        assertEquals("ru caption 1 & more…", line.caption());
    }

    @Test
    void cardWithoutAudioHasNoVoiceLines() {
        var page = CardPageParser.parse(FakeTavernSite.page(1003, "en"), PAGE_URL, "en");

        assertTrue(page.voiceLines().isEmpty());
    }

    @Test
    void unknownMarkupDegradesToEmptyValues() {
        var page = CardPageParser.parse("<html><body>maintenance</body></html>", PAGE_URL, "en");

        assertEquals("", page.name());
        assertEquals("", page.gameVersion());
        assertTrue(page.attributes().isEmpty());
        assertTrue(page.voiceLines().isEmpty());
        assertTrue(page.stylesheets().isEmpty());
    }

    @Test
    void relativeAudioLinksResolveAgainstThePage() {
        var html = """
                <a class="card-audio-download" href="/audio/card/current/en/X_1.mp3">d</a>
                <a class="audio-play pointer">&#8227; Hi</a>
                """;

        var line = CardPageParser.parse(html, PAGE_URL, "en").voiceLines().getFirst();

        assertEquals(URI.create("https://cards.example/audio/card/current/en/X_1.mp3"), line.url());
        assertEquals("Hi", line.caption());
    }
}
