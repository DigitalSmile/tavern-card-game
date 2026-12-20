package io.github.digitalsmile.tavern.tools.premium.manifest;

import io.github.digitalsmile.tavern.faces.premium.PremiumCatalog;
import io.github.digitalsmile.tavern.faces.premium.PremiumStream;
import io.github.digitalsmile.tavern.json.JsonNull;
import io.github.digitalsmile.tavern.json.JsonNumber;
import io.github.digitalsmile.tavern.tools.premium.align.Alignment;
import io.github.digitalsmile.tavern.tools.premium.encode.StreamProfile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PremiumManifestTest {

    static BakedCard baked(int id) {
        return new BakedCard(id, id / 100, Optional.of(Duration.ofMillis(20_017)), List.of(
                new BakedStream(StreamProfile.BOARD, id + "-board.webm", 1_000, "vp9", 270, 388,
                        Duration.ofMillis(20_017), false).withPoster("posters/" + id + "-board.jpg"),
                new BakedStream(StreamProfile.INSPECT, id + "-inspect.webm", 3_000, "av1", 558, 800,
                        Duration.ofMillis(20_040), true)),
                Optional.of(new Alignment(52, 88, 853, 1255, 0.4444)), false, Optional.empty());
    }

    static BakedCard failed(int id) {
        return new BakedCard(id, 1, Optional.empty(), List.of(), Optional.empty(), false, Optional.of("ffmpeg exited with 1"));
    }

    @Test
    void writesStreamsAlignmentAndProfiles() {
        var manifest = new PremiumManifest();
        manifest.putAll(List.of(baked(112101)));
        var json = manifest.json();
        assertEquals(PremiumManifest.SCHEMA, json.integer("schema"));
        assertEquals(2, json.array("profiles").size());
        var card = json.object("cards").object("112101");
        assertEquals("112101-board.webm", card.object("streams").object("board").string("file"));
        assertEquals(20_040, card.object("streams").object("inspect").integer("durationMs"));
        assertEquals(new JsonNumber("0.444"), card.object("alignment").get("score"));
        assertTrue(card.object("alignment").bool("trusted", false));
        assertFalse(card.has("error"));
        assertFalse(card.has("placeholderArt"), "only placeholders say so");
        assertEquals("posters/112101-board.jpg", card.object("streams").object("board").string("poster"));
        assertEquals(JsonNull.INSTANCE, card.object("streams").object("inspect").get("poster"), "none yet");
    }

    @Test
    void aRecordedAlignmentReadsBack(@TempDir Path dir) throws IOException {
        var file = dir.resolve("manifest.json");
        var manifest = new PremiumManifest();
        manifest.putAll(List.of(baked(1), failed(2)));
        manifest.write(file);
        var loaded = PremiumManifest.load(file);
        assertEquals(Optional.of(new Alignment(52, 88, 853, 1255, 0.444)), loaded.alignment(1), "the score as written");
        assertEquals(Optional.empty(), loaded.alignment(2));
        assertEquals(Optional.empty(), loaded.alignment(3));
    }

    @Test
    void theGameReadsWhatTheBakeWrites(@TempDir Path dir) throws IOException {
        var manifest = new PremiumManifest();
        var card = baked(112101);
        manifest.putAll(List.of(card, new BakedCard(122105, 5, card.sourceDuration(), card.streams(), Optional.empty(),
                true, Optional.empty()), failed(200001)));
        manifest.write(dir.resolve(PremiumCatalog.MANIFEST));

        var catalog = PremiumCatalog.read(dir.resolve(PremiumCatalog.MANIFEST));

        assertEquals(PremiumManifest.SCHEMA, PremiumCatalog.SCHEMA);
        assertEquals(2, catalog.size(), "the failed card is left out");
        var read = catalog.card(112101).orElseThrow();
        assertEquals(new PremiumStream("112101-board.webm", 270, 388, false, Optional.of("posters/112101-board.jpg")),
                read.board().orElseThrow());
        assertEquals(Optional.empty(), read.inspect().orElseThrow().poster());
        assertTrue(catalog.card(122105).orElseThrow().placeholderArt());
        assertEquals(StreamProfile.BOARD.cliName(), PremiumCatalog.BOARD);
        assertEquals(StreamProfile.INSPECT.cliName(), PremiumCatalog.INSPECT);
    }

    @Test
    void aPlaceholderArtIsMarked() {
        var card = baked(112101);
        var placeholder = new BakedCard(card.cardId(), card.artId(), card.sourceDuration(), card.streams(),
                Optional.empty(), true, Optional.empty());
        var json = PremiumManifest.json(placeholder);
        assertTrue(json.bool("placeholderArt", false));
        assertEquals(JsonNull.INSTANCE, json.get("alignment"));
    }

    @Test
    void mergesAcrossRunsAndKnowsWhatFailed(@TempDir Path dir) throws IOException {
        var file = dir.resolve("manifest.json");
        var first = new PremiumManifest();
        first.putAll(List.of(baked(1), failed(2)));
        first.write(file);
        var second = PremiumManifest.load(file);
        assertTrue(second.baked(1));
        assertFalse(second.baked(2), "an entry with an error is not baked");
        assertFalse(second.baked(3));
        second.putAll(List.of(baked(2)));
        second.write(file);
        var third = PremiumManifest.load(file);
        assertEquals(2, third.size());
        assertTrue(third.baked(2));
        assertEquals(JsonNull.INSTANCE, PremiumManifest.json(failed(4)).get("alignment"));
    }

    @Test
    void aMissingManifestIsEmpty(@TempDir Path dir) throws IOException {
        assertEquals(0, PremiumManifest.load(dir.resolve("absent.json")).size());
    }
}
