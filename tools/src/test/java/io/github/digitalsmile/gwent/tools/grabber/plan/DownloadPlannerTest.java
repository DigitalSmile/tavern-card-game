package io.github.digitalsmile.gwent.tools.grabber.plan;

import io.github.digitalsmile.gwent.tools.dump.DumpReader;
import io.github.digitalsmile.gwent.tools.grabber.AssetKind;
import io.github.digitalsmile.gwent.tools.grabber.FakeGwentSite;
import io.github.digitalsmile.gwent.tools.grabber.GrabberConfig;
import io.github.digitalsmile.gwent.tools.grabber.layout.AssetLayout;
import io.github.digitalsmile.gwent.tools.grabber.layout.SiteUrls;
import io.github.digitalsmile.gwent.tools.grabber.page.CardPageParser;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DownloadPlannerTest {

    private static final URI BASE = URI.create("http://mirror.local");

    @Test
    void deduplicatesSharedArtAndVoiceLinesAndRebasesPageLinks() throws Exception {
        var config = config("--cards", "1001,1002", "--art-formats", "jpg,png", "--locales", "en");
        var dump = DumpReader.read(fixture());
        var cards = dump.cards().stream().filter(c -> c.cardId() <= 1002).toList();
        var pages = Map.of(
                1001, Map.of("en", CardPageParser.parse(FakeGwentSite.page(1001, "en"), URI.create("https://gwent.one/en/card/1001"), "en")),
                1002, Map.of("en", CardPageParser.parse(FakeGwentSite.page(1002, "en"), URI.create("https://gwent.one/en/card/1002"), "en")));
        var ui = List.of(URI.create("https://gwent.one/img/assets/high/other/border_gold.png"));

        var plan = new DownloadPlanner(config, new AssetLayout(Path.of("out")), new SiteUrls(BASE)).plan(cards, pages, ui);

        var art = plan.stream().filter(d -> d.kind() == AssetKind.ART).toList();
        assertEquals(2, art.size(), "one art id × two formats, max size only");
        var jpg = art.getFirst();
        assertEquals(URI.create("http://mirror.local/image/gwent/assets/card/art/max/501.jpg"), jpg.url());
        assertEquals(List.of("high", "medium", "low"), fallbackSizes(jpg));
        var premium = plan.stream().filter(d -> d.kind() == AssetKind.PREMIUM).map(d -> d.url().toString()).toList();
        assertEquals(List.of("http://mirror.local/video/card/premium/1001.mp4", "http://mirror.local/video/card/premium/1002.mp4"), premium);
        var audio = plan.stream().filter(d -> d.kind() == AssetKind.AUDIO).map(d -> d.target().toString()).toList();
        assertEquals(List.of(Path.of("out/audio/en/HERO_A_0001.mp3").toString(), Path.of("out/audio/en/HERO_A_0002.mp3").toString()), audio);
        var uiDownload = plan.stream().filter(d -> d.kind() == AssetKind.UI).findFirst().orElseThrow();
        assertTrue(uiDownload.fallback().isEmpty(), "a single referenced size has no fallback");
        assertEquals(URI.create("http://mirror.local/img/assets/high/other/border_gold.png"), uiDownload.url());
        assertTrue(plan.stream().allMatch(d -> d.url().getHost().equals("mirror.local")));
    }

    @Test
    void cardBacksAreOnePerFactionInFirstSeenOrder() throws Exception {
        var config = config("--kinds", "cardback");
        var cards = DumpReader.read(fixture()).cards();

        var plan = new DownloadPlanner(config, new AssetLayout(Path.of("out")), new SiteUrls(BASE)).plan(cards, Map.of(), List.of());

        assertEquals(List.of("nilfgaard", "northern_realms", "neutral", "syndicate", "monster", "skellige"),
                List.copyOf(DownloadPlanner.cardBackSlugs(cards)));
        assertEquals(6, plan.size());
        var first = plan.getFirst();
        assertEquals(AssetKind.CARDBACK, first.kind());
        assertEquals(URI.create("http://mirror.local/image/assets/cardback/default-nilfgaard.png"), first.url());
        assertEquals(Path.of("out/cardbacks/nilfgaard.png"), first.target());
    }

    @Test
    void uiAssetsKeepTheLargestReferencedSizeWithSmallerOnesAsFallbacks() throws Exception {
        var config = config("--kinds", "ui");
        var ui = List.of(
                URI.create("https://gwent.one/img/assets/low/other/border_gold.png"),
                URI.create("https://gwent.one/img/assets/max/other/border_gold.png"),
                URI.create("https://gwent.one/img/assets/high/other/border_gold.png"),
                URI.create("https://gwent.one/ss/font/gnum.ttf"));

        var plan = new DownloadPlanner(config, new AssetLayout(Path.of("out")), new SiteUrls(BASE)).plan(List.of(), Map.of(), ui);

        assertEquals(2, plan.size());
        var border = plan.getFirst();
        assertEquals(URI.create("http://mirror.local/img/assets/max/other/border_gold.png"), border.url());
        assertEquals(URI.create("http://mirror.local/img/assets/high/other/border_gold.png"), border.fallback().orElseThrow().url());
        assertEquals(URI.create("http://mirror.local/img/assets/low/other/border_gold.png"),
                border.fallback().orElseThrow().fallback().orElseThrow().url());
        assertEquals(URI.create("http://mirror.local/ss/font/gnum.ttf"), plan.get(1).url());
    }

    private static List<String> fallbackSizes(Download download) {
        var sizes = new ArrayList<String>();
        for (var d = download.fallback(); d.isPresent(); d = d.get().fallback()) {
            sizes.add(d.get().url().getPath().split("/")[6]);
        }
        return sizes;
    }

    @Test
    void onlyRequestedKindsArePlanned() throws Exception {
        var config = config("--kinds", "premium", "--premium-formats", "webm");
        var cards = DumpReader.read(fixture()).cards();

        var plan = new DownloadPlanner(config, new AssetLayout(Path.of("out")), new SiteUrls(BASE)).plan(cards, Map.of(), List.of());

        assertEquals(cards.size(), plan.size());
        assertTrue(plan.stream().allMatch(d -> d.kind() == AssetKind.PREMIUM && d.url().getPath().endsWith(".webm")));
    }

    private static GrabberConfig config(String... options) throws Exception {
        var args = new ArrayList<>(List.of("--data", fixture().toString()));
        args.addAll(List.of(options));
        return GrabberConfig.fromArgs(args);
    }

    private static Path fixture() throws Exception {
        return Path.of(DownloadPlannerTest.class.getResource("/fixtures/data.json").toURI());
    }
}
