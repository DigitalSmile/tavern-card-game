package io.github.digitalsmile.tavern.tools.grabber;

import io.github.digitalsmile.tavern.cards.fixture.FixtureDump;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.tools.grabber.manifest.ManifestEntry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// End-to-end runs against [FakeTavernSite].
class GrabberTest {

    @TempDir
    Path out;

    private FakeTavernSite site;
    private final ByteArrayOutputStream logBuffer = new ByteArrayOutputStream();

    @BeforeEach
    void startSite() throws IOException {
        site = new FakeTavernSite();
    }

    @AfterEach
    void stopSite() {
        site.close();
    }

    @Test
    void fullRunCollectsEveryKindAndWritesIndexCardsAndManifest() throws Exception {
        var report = grab("--cards", "1001,1002,1003");

        assertEquals(0, report.exitCode(), log());
        // Art: max size only; 1001 and 1002 share art 501. Art 503 has no max, so high stands in.
        assertEquals(2, report.count("art", ManifestEntry.OK));
        assertEquals(0, report.count("art", ManifestEntry.MISSING));
        assertArrayEquals(FakeTavernSite.assetBody("/image/cards/assets/card/art/max/501.jpg"),
                Files.readAllBytes(out.resolve("art/max/501.jpg")));
        assertTrue(Files.isRegularFile(out.resolve("art/high/503.jpg")));
        assertEquals(0, site.requests("/image/cards/assets/card/art/high/501.jpg"));
        assertEquals(0, site.requests("/image/cards/assets/card/art/low/501.jpg"));
        assertEquals(0, site.requests("/image/cards/assets/card/art/medium/503.jpg"));
        // Premium: only 1001 has one.
        assertEquals(1, report.count("premium", ManifestEntry.OK));
        assertEquals(2, report.count("premium", ManifestEntry.MISSING));
        assertTrue(Files.isRegularFile(out.resolve("premium/1001.mp4")));
        // Audio: 2 distinct lines × 2 locales; the shared line is fetched once per locale.
        assertEquals(4, report.count("audio", ManifestEntry.OK));
        assertTrue(Files.isRegularFile(out.resolve("audio/ru/HERO_A_0002.mp3")));
        assertEquals(1, site.requests("/audio/card/current/en/HERO_A_0002.mp3"));
        // UI: frame assets resolved relative to the stylesheet, foreign host and data URIs dropped;
        // only the largest referenced size of each, smaller ones only when the largest is missing.
        assertTrue(Files.isRegularFile(out.resolve("ui/img/assets/max/other/border_gold.png")));
        assertEquals(0, site.requests("/img/assets/high/other/border_gold.png"));
        assertEquals(0, site.requests("/img/assets/low/other/border_gold.png"));
        assertTrue(Files.isRegularFile(out.resolve("ui/img/assets/high/banner/default_nilfgaard.png")));
        assertFalse(Files.exists(out.resolve("ui/img/assets/max/banner/default_nilfgaard.png")));
        assertTrue(Files.isRegularFile(out.resolve("ui/img/assets/high/other/rarity_epic.png")));
        assertTrue(Files.isRegularFile(out.resolve("ui/ss/font/gnum.ttf")));
        assertTrue(Files.isRegularFile(out.resolve("ui/css/site.css")));
        assertEquals(1, report.count("ui", ManifestEntry.MISSING), "only the asset missing in every size");
        assertEquals(4, report.count("ui", ManifestEntry.OK));
        assertEquals(0, site.requests("/img/assets/high/other/commented.png"));

        // Card backs: one per faction of the selected cards (Nilfgaard, Northern Realms, Neutral).
        assertEquals(3, report.count("cardback", ManifestEntry.OK));
        assertArrayEquals(FakeTavernSite.assetBody("/image/assets/cardback/default-northern_realms.png"),
                Files.readAllBytes(out.resolve("cardbacks/northern_realms.png")));

        var index = json(out.resolve("index.json"));
        assertEquals("cardbacks/nilfgaard.png", index.object("cardBacks").string("nilfgaard"));
        assertEquals(3, index.object("cardBacks").members().size());
        assertEquals("14.4.0", index.string("dumpVersion"));
        assertEquals("14.9.0", index.string("siteVersion"));
        var hero = index.object("cards").object("1001");
        assertEquals(List.of("max"), List.copyOf(hero.object("art").members().keySet()));
        assertEquals("art/max/501.jpg", hero.object("art").object("max").string("jpg"));
        assertEquals("art/high/503.jpg", index.object("cards").object("1003").object("art").object("high").string("jpg"));
        assertTrue(hero.object("premium").bool("available", false));
        assertEquals("premium/1001.mp4", hero.object("premium").object("files").string("mp4"));
        var lines = hero.array("voiceLines");
        assertEquals(2, lines.size());
        var first = lines.get(0).asObject();
        assertEquals("HERO_A_0001", first.string("lineId"));
        assertEquals("en caption 1 & more…", first.object("captions").string("en"));
        assertEquals("ru caption 1 & more…", first.object("captions").string("ru"));
        assertEquals("audio/ru/HERO_A_0001.mp3", first.object("files").string("ru"));
        assertFalse(index.object("cards").object("1002").object("premium").bool("available", true));

        var card = json(out.resolve("cards/1001.json"));
        assertEquals(1001, card.integer("id"));
        assertEquals("Nilfgaard", card.object("dump").object("attributes").string("faction"));
        assertEquals("7", card.object("site").object("attributes").string("power"));
        var en = card.object("site").object("locales").object("en");
        assertEquals("EN Card 1001", en.string("name"));
        assertEquals("Deploy: Damage a unit by 3.\nThen boost self by 1.", en.string("ability"));
        assertEquals("Deploy: Trigger this ability when played.", en.array("keywords").get(0).asText());
        assertEquals("EN flavor.", en.string("flavor"));
        assertEquals("RU Card 1001", card.object("site").object("locales").object("ru").string("name"));

        var manifest = json(out.resolve("manifest.json"));
        var art = manifest.array("files").values().stream().map(v -> v.asObject())
                .filter(f -> f.string("path").equals("art/max/501.jpg")).findFirst().orElseThrow();
        assertEquals(64, art.string("sha256").length());
        var fallback = manifest.array("files").values().stream().map(v -> v.asObject())
                .filter(f -> f.string("path").equals("art/high/503.jpg")).findFirst().orElseThrow();
        assertEquals("largest size missing: art/max/503.jpg", fallback.string("detail"));
    }

    @Test
    void secondRunResumesFromDiskWithoutRequestingAssetsAgain() throws Exception {
        grab("--cards", "1001");
        var requestsAfterFirstRun = site.totalRequests();
        var digestBefore = json(out.resolve("manifest.json"));

        var report = grab("--cards", "1001");

        assertEquals(0, report.exitCode());
        // Pages, stylesheet, art, premium and audio come from disk; only the one UI asset that
        // answered 404 has nothing cached and is asked again.
        assertEquals(1, site.totalRequests() - requestsAfterFirstRun, log());
        assertEquals(2, site.requests("/img/assets/high/other/does_not_exist.png"));
        assertEquals(digestBefore.array("files"), json(out.resolve("manifest.json")).array("files"));
    }

    @Test
    void resumedRunDoesNotAskAgainForALargestSizeThatWasMissing() throws Exception {
        grab("--cards", "1003", "--kinds", "art");
        grab("--cards", "1003", "--kinds", "art");

        assertEquals(1, site.requests("/image/cards/assets/card/art/max/503.jpg"));
        assertEquals(1, site.requests("/image/cards/assets/card/art/high/503.jpg"));
        assertEquals("art/high/503.jpg", json(out.resolve("index.json")).object("cards").object("1003")
                .object("art").object("high").string("jpg"));
    }

    @Test
    void forceDownloadsAgain() throws Exception {
        grab("--cards", "1001", "--kinds", "art");
        grab("--cards", "1001", "--kinds", "art", "--force");

        assertEquals(2, site.requests("/image/cards/assets/card/art/max/501.jpg"));
    }

    @Test
    void retriesServerErrors() throws Exception {
        site.failFirst("/image/cards/assets/card/art/max/501.jpg", 2);

        var report = grab("--cards", "1001", "--kinds", "art");

        assertEquals(1, report.count("art", ManifestEntry.OK));
        assertEquals(3, site.requests("/image/cards/assets/card/art/max/501.jpg"));
    }

    @Test
    void reportsFailureWhenRetriesAreExhausted() throws Exception {
        site.failFirst("/image/cards/assets/card/art/max/501.jpg", 10);

        var report = grab("--cards", "1001", "--kinds", "art", "--retries", "1");

        assertEquals(2, report.exitCode());
        assertEquals(1, report.failures().size());
        assertFalse(Files.exists(out.resolve("art/max/501.jpg")));
        assertEquals(0, site.requests("/image/cards/assets/card/art/high/501.jpg"), "only a 404 falls back");
        assertTrue(log().contains("failed"), log());
    }

    @Test
    void artOnlyNeedsNoPages() throws Exception {
        grab("--kinds", "art", "--factions", "Monster");

        assertEquals(0, site.requests("/en/card/1005"));
        assertEquals(1, site.requests("/image/cards/assets/card/art/max/505.jpg"));
        assertEquals(0, site.requests("/image/cards/assets/card/art/max/501.jpg"));
    }

    @Test
    void uiOnlyFetchesASinglePage() throws Exception {
        grab("--kinds", "ui");

        var pages = 0;
        for (var id = 1001; id <= 1006; id++) {
            pages += site.requests("/en/card/" + id) + site.requests("/ru/card/" + id);
        }
        assertEquals(1, pages);
        assertTrue(Files.isRegularFile(out.resolve("ui/img/assets/max/other/border_gold.png")));
    }

    @Test
    void dryRunFetchesPagesButNoAssetsAndWritesNoOutputs() throws Exception {
        var report = grab("--cards", "1001", "--dry-run");

        assertEquals(0, site.requests("/image/cards/assets/card/art/max/501.jpg"));
        assertEquals(1, site.requests("/en/card/1001"));
        assertTrue(report.count("audio", ManifestEntry.PLANNED) > 0);
        assertFalse(Files.exists(out.resolve("index.json")));
        assertFalse(Files.exists(out.resolve("manifest.json")));
    }

    @Test
    void restrictedRunKeepsIndexEntriesOfOtherCards() throws Exception {
        grab("--cards", "1001", "--kinds", "art");
        grab("--cards", "1003", "--kinds", "art");

        var cards = json(out.resolve("index.json")).object("cards");
        assertTrue(cards.has("1001"));
        assertTrue(cards.has("1003"));
    }

    @Test
    void cardBacksFollowTheSelectedFactions() throws Exception {
        var report = grab("--kinds", "cardback");

        // Skellige's only fixture card refers to coins, so it is skipped and its back with it.
        assertEquals(4, report.count("cardback", ManifestEntry.OK));
        assertEquals(0, report.count("cardback", ManifestEntry.MISSING));
        assertEquals(1, site.requests("/image/assets/cardback/default-monster.png"));
        var backs = json(out.resolve("index.json")).object("cardBacks");
        assertEquals(List.of("monster", "neutral", "nilfgaard", "northern_realms"),
                List.copyOf(backs.members().keySet()));
        assertEquals(4, site.totalRequests(), "no pages are needed for card backs");
    }

    @Test
    void missingCardBacksStayOutOfTheIndex() throws Exception {
        var report = grab("--kinds", "cardback", "--include-excluded");

        assertEquals(5, report.count("cardback", ManifestEntry.OK));
        assertEquals(1, report.count("cardback", ManifestEntry.MISSING));
        assertEquals(0, report.exitCode());
        var backs = json(out.resolve("index.json")).object("cardBacks");
        assertEquals(List.of("monster", "neutral", "nilfgaard", "northern_realms", "skellige"),
                List.copyOf(backs.members().keySet()));
        assertEquals(6, site.totalRequests(), "no pages are needed for card backs");
    }

    @Test
    void cardBacksOfEarlierRunsSurviveARestrictedRun() throws Exception {
        grab("--kinds", "cardback", "--factions", "Monster");
        grab("--kinds", "cardback", "--factions", "Nilfgaard");

        var backs = json(out.resolve("index.json")).object("cardBacks");
        assertEquals(List.of("monster", "nilfgaard"), List.copyOf(backs.members().keySet()));
    }

    @Test
    void syndicateAndCoinCardsAreSkippedByDefault() throws Exception {
        var report = grab("--kinds", "art");

        assertEquals(4, report.cards());
        assertEquals(0, site.requests("/image/cards/assets/card/art/max/504.jpg"), "Syndicate");
        assertEquals(0, site.requests("/image/cards/assets/card/art/max/506.jpg"), "refers to coins");
        assertEquals(0, site.requests("/image/assets/cardback/default-syndicate.png"));
        assertFalse(json(out.resolve("index.json")).object("cards").has("1004"));
        assertTrue(log().contains("Syndicate and coin cards skipped"), log());
    }

    @Test
    void namingAnExcludedCardGrabsNothingWithoutTheFlag() throws Exception {
        var report = grab("--kinds", "art", "--cards", "1004");

        assertEquals(0, report.cards());
        assertEquals(0, site.requests("/image/cards/assets/card/art/max/504.jpg"));
    }

    @Test
    void includeExcludedGrabsEveryCardOfTheDump() throws Exception {
        var report = grab("--kinds", "art", "--include-excluded");

        assertEquals(6, report.cards());
        assertEquals(1, site.requests("/image/cards/assets/card/art/max/504.jpg"));
        assertEquals(1, site.requests("/image/cards/assets/card/art/max/506.jpg"));
        assertFalse(log().contains("Syndicate and coin cards skipped"), log());
    }

    @Test
    void runsWithOtherKindsOrForceKeepEarlierIndexAndManifestData() throws Exception {
        grab("--cards", "1001");
        var before = json(out.resolve("index.json")).object("cards").object("1001");
        var filesBefore = json(out.resolve("manifest.json")).array("files").size();

        grab("--cards", "1001", "--kinds", "cardback");
        grab("--cards", "1001", "--kinds", "cardback", "--force");

        var after = json(out.resolve("index.json")).object("cards").object("1001");
        assertEquals(before.object("art"), after.object("art"));
        assertEquals(before.object("premium"), after.object("premium"));
        assertEquals(before.array("voiceLines"), after.array("voiceLines"));
        assertEquals(filesBefore, json(out.resolve("manifest.json")).array("files").size());
        assertEquals(2, site.requests("/image/assets/cardback/default-nilfgaard.png"), "--force still re-downloads");
    }

    @Test
    void limitCapsTheSelection() throws Exception {
        var report = grab("--kinds", "art", "--limit", "2");

        assertEquals(2, report.cards());
    }

    private GrabReport grab(String... options) throws Exception {
        var args = new ArrayList<>(List.of(
                "--data", FixtureDump.path().toString(),
                "--out", out.toString(),
                "--base-url", site.base().toString(),
                "--canonical-url", FakeTavernSite.CANONICAL_URL,
                "--art-root", FakeTavernSite.ART_ROOT,
                "--delay-ms", "0",
                "--retry-delay-ms", "1"));
        args.addAll(List.of(options));
        var config = GrabberConfig.fromArgs(args);
        return new Grabber(config, new PrintStream(logBuffer, true, StandardCharsets.UTF_8)).run();
    }

    private String log() {
        return logBuffer.toString(StandardCharsets.UTF_8);
    }


    private static JsonObject json(Path file) throws IOException {
        return JsonReader.read(file).asObject();
    }
}
