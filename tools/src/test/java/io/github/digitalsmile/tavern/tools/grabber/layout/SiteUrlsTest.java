package io.github.digitalsmile.tavern.tools.grabber.layout;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SiteUrlsTest {

    private final SiteUrls canonical = new SiteUrls("https://cards.example/", Optional.empty(),
            Optional.of("/pictures/card-art/"));
    private final SiteUrls local = new SiteUrls("http://127.0.0.1:8080", Optional.of("https://cards.example/"),
            Optional.empty());

    @Test
    void buildsTheObservedUrlScheme() {
        assertEquals(URI.create("https://cards.example/ru/card/112101"), canonical.cardPage("ru", 112101));
        assertEquals(URI.create("https://cards.example/pictures/card-art/max/1007.png"), canonical.art("max", 1007, "png"));
        assertEquals(URI.create("https://cards.example/video/card/premium/112101.webm"), canonical.premium(112101, "webm"));
        assertEquals(URI.create("https://cards.example/image/assets/cardback/default-northern_realms.png"),
                canonical.cardBack(SiteUrls.factionSlug("Northern Realms")));
    }

    @Test
    void factionSlugsMatchTheCardBackFileNames() {
        assertEquals("northern_realms", SiteUrls.factionSlug("Northern Realms"));
        assertEquals("monster", SiteUrls.factionSlug("Monster"));
        assertEquals("scoiatael", SiteUrls.factionSlug(" Scoiatael "));
    }

    @Test
    void hostsIncludeTheCanonicalSiteOnce() {
        assertEquals(Set.of("cards.example"), canonical.hosts());
        assertEquals(Set.of("127.0.0.1", "cards.example"), local.hosts());
    }

    @Test
    void rebasesCanonicalLinksOntoTheConfiguredBase() {
        assertEquals(URI.create("http://127.0.0.1:8080/audio/card/current/en/A.mp3?x=1"),
                local.rebase(URI.create("https://cards.example/audio/card/current/en/A.mp3?x=1")));
        assertEquals(URI.create("http://127.0.0.1:8080/ss/a.css"), local.rebase(URI.create("/ss/a.css")));
        assertEquals(URI.create("https://fonts.example.com/f.woff2"), local.rebase(URI.create("https://fonts.example.com/f.woff2")));
    }

    @Test
    void aMirrorPrefixAppliesToBothArtworkAndAbsoluteCanonicalLinks() {
        var mirror = new SiteUrls("https://mirror.example/catalog/", Optional.of("https://cards.example"),
                Optional.of("/pictures/card-art"));
        assertEquals(URI.create("https://mirror.example/catalog/pictures/card-art/high/1007.jpg"),
                mirror.art("high", 1007, "jpg"));
        assertEquals(URI.create("https://mirror.example/catalog/ss/font%20sheet.png?v=2"),
                mirror.rebase(URI.create("https://cards.example/ss/font%20sheet.png?v=2")));
    }

    @Test
    void preservesAnArtworkOrStylesheetPathAlreadyBelowTheMirrorPrefix() {
        var mirror = new SiteUrls("https://mirror.example/catalog", Optional.of("https://cards.example"),
                Optional.empty());
        var stylesheet = URI.create("https://mirror.example/catalog/ss/theme/main.css");
        var picture = stylesheet.resolve("../font%20sheet.png?v=2");
        assertEquals(picture, mirror.rebase(picture));
        assertEquals(URI.create("https://mirror.example/catalog/catalogue/picture.png"),
                mirror.rebase(URI.create("https://mirror.example/catalogue/picture.png")));
    }
}
