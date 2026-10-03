package io.github.digitalsmile.gwent.tools.grabber.css;

import io.github.digitalsmile.gwent.tools.grabber.FakeGwentSite;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StylesheetHarvesterTest {

    private final StylesheetHarvester harvester = new StylesheetHarvester(StylesheetHarvester.DEFAULT_EXTENSIONS);

    @Test
    void resolvesRelativeAndAbsoluteReferencesOnAllowedHostsOnly() {
        var found = harvester.harvest(FakeGwentSite.CSS, URI.create("https://gwent.one/ss/site.css"), Set.of("gwent.one"));

        assertEquals(List.of(
                URI.create("https://gwent.one/img/assets/high/other/border_gold.png"),
                URI.create("https://gwent.one/img/assets/high/banner/default_nilfgaard.png"),
                URI.create("https://gwent.one/img/assets/high/other/rarity_epic.png"),
                URI.create("https://gwent.one/img/assets/high/other/does_not_exist.png"),
                URI.create("https://gwent.one/ss/font/gnum.ttf"),
                URI.create("https://gwent.one/img/assets/max/other/border_gold.png"),
                URI.create("https://gwent.one/img/assets/low/other/border_gold.png"),
                URI.create("https://gwent.one/img/assets/max/banner/default_nilfgaard.png")), List.copyOf(found));
    }

    @Test
    void filtersByExtensionAndDeduplicates() {
        var css = "a{b:url(x.png)} c{d:url(x.png)} e{f:url(font.eot)} g{h:url(dir/)}";

        var found = harvester.harvest(css, URI.create("https://gwent.one/css/s.css"), Set.of("gwent.one"));

        assertEquals(List.of(URI.create("https://gwent.one/css/x.png")), List.copyOf(found));
    }

    @Test
    void referencesClimbingAboveTheRootAreClampedLikeBrowsersDo() {
        var css = ".deck { background: url(\"../../gwent/img/deck/border-gold.png\"); }";

        var found = harvester.harvest(css, URI.create("https://gwent.one/ss/rebuild_2021.css"), Set.of("gwent.one"));

        assertEquals(List.of(URI.create("https://gwent.one/gwent/img/deck/border-gold.png")), List.copyOf(found));
    }

    @Test
    void extensionIgnoresDotsInDirectories() {
        assertEquals("", StylesheetHarvester.extension("/v1.2/file"));
        assertEquals("png", StylesheetHarvester.extension("/a/B.PNG"));
    }
}
