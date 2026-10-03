package io.github.digitalsmile.gwent.tools.grabber.layout;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SiteUrlsTest {

    private final SiteUrls canonical = new SiteUrls(URI.create("https://gwent.one/"));
    private final SiteUrls local = new SiteUrls(URI.create("http://127.0.0.1:8080"));

    @Test
    void buildsTheObservedUrlScheme() {
        assertEquals(URI.create("https://gwent.one/ru/card/112101"), canonical.cardPage("ru", 112101));
        assertEquals(URI.create("https://gwent.one/image/gwent/assets/card/art/max/1007.png"), canonical.art("max", 1007, "png"));
        assertEquals(URI.create("https://gwent.one/video/card/premium/112101.webm"), canonical.premium(112101, "webm"));
        assertEquals(URI.create("https://gwent.one/image/assets/cardback/default-northern_realms.png"),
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
        assertEquals(Set.of("gwent.one"), canonical.hosts());
        assertEquals(Set.of("127.0.0.1", "gwent.one"), local.hosts());
    }

    @Test
    void rebasesCanonicalLinksOntoTheConfiguredBase() {
        assertEquals(URI.create("http://127.0.0.1:8080/audio/card/current/en/A.mp3?x=1"),
                local.rebase(URI.create("https://gwent.one/audio/card/current/en/A.mp3?x=1")));
        assertEquals(URI.create("http://127.0.0.1:8080/ss/a.css"), local.rebase(URI.create("/ss/a.css")));
        assertEquals(URI.create("https://fonts.example.com/f.woff2"), local.rebase(URI.create("https://fonts.example.com/f.woff2")));
    }
}
