package io.github.digitalsmile.tavern.tools.grabber.css;

import io.github.digitalsmile.tavern.tools.grabber.FakeTavernSite;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StylesheetHarvesterTest {

    private final StylesheetHarvester harvester = new StylesheetHarvester(StylesheetHarvester.DEFAULT_EXTENSIONS);

    @Test
    void resolvesRelativeAndAbsoluteReferencesOnAllowedHostsOnly() {
        var found = harvester.harvest(FakeTavernSite.CSS, URI.create("https://cards.example/ss/site.css"), Set.of("cards.example"));

        assertEquals(List.of(
                URI.create("https://cards.example/img/assets/high/other/border_gold.png"),
                URI.create("https://cards.example/img/assets/high/banner/default_nilfgaard.png"),
                URI.create("https://cards.example/img/assets/high/other/rarity_epic.png"),
                URI.create("https://cards.example/img/assets/high/other/does_not_exist.png"),
                URI.create("https://cards.example/ss/font/gnum.ttf"),
                URI.create("https://cards.example/img/assets/max/other/border_gold.png"),
                URI.create("https://cards.example/img/assets/low/other/border_gold.png"),
                URI.create("https://cards.example/img/assets/max/banner/default_nilfgaard.png")), List.copyOf(found));
    }

    @Test
    void filtersByExtensionAndDeduplicates() {
        var css = "a{b:url(x.png)} c{d:url(x.png)} e{f:url(font.eot)} g{h:url(dir/)}";

        var found = harvester.harvest(css, URI.create("https://cards.example/css/s.css"), Set.of("cards.example"));

        assertEquals(List.of(URI.create("https://cards.example/css/x.png")), List.copyOf(found));
    }

    @Test
    void referencesClimbingAboveTheRootAreClampedLikeBrowsersDo() {
        var css = ".deck { background: url(\"../../catalog/img/deck/border-gold.png\"); }";

        var found = harvester.harvest(css, URI.create("https://cards.example/ss/rebuild_2021.css"), Set.of("cards.example"));

        assertEquals(List.of(URI.create("https://cards.example/catalog/img/deck/border-gold.png")), List.copyOf(found));
    }

    @Test
    void extensionIgnoresDotsInDirectories() {
        assertEquals("", StylesheetHarvester.extension("/v1.2/file"));
        assertEquals("png", StylesheetHarvester.extension("/a/B.PNG"));
    }
}
