package io.github.digitalsmile.tavern.tools.grabber;

import io.github.digitalsmile.tavern.tools.common.UsageException;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GrabberConfigTest {

    @Test
    void defaultsMatchThePlan() {
        var config = configure();

        assertEquals(EnumSet.allOf(AssetKind.class), EnumSet.copyOf(config.kinds()));
        assertEquals(List.of("en", "ru"), config.locales());
        assertEquals(List.of("jpg"), config.artFormats());
        assertEquals(List.of("mp4"), config.premiumFormats());
        assertEquals(Path.of("dump"), config.out());
        assertEquals(URI.create(FakeTavernSite.CANONICAL_URL), config.urls().base());
        assertEquals(4, config.http().concurrency());
        assertEquals(Duration.ofMillis(200), config.http().requestInterval());
        assertEquals("tavern-card-game-asset-grabber/0.1", config.http().userAgent());
        assertFalse(config.force());
        assertFalse(config.dryRun());
        assertFalse(config.includeExcluded(), "the cards card-import drops are skipped");
    }

    @Test
    void parsesSelections() {
        var config = configure("--kinds", "art,audio", "--cards", "1,2", "--factions", "Nilfgaard,Northern Realms",
                "--limit", "3", "--force", "--dry-run", "--include-excluded");

        assertEquals(EnumSet.of(AssetKind.ART, AssetKind.AUDIO), EnumSet.copyOf(config.kinds()));
        assertEquals(Set.of(1, 2), config.cardIds());
        assertEquals(Set.of("Nilfgaard", "Northern Realms"), config.factions());
        assertEquals(3, config.limit());
        assertTrue(config.includeExcluded());
        assertTrue(config.force());
        assertTrue(config.dryRun());
    }

    @Test
    void rejectsBadInput() {
        assertThrows(UsageException.class, () -> configure("--kinds", "video"));
        assertThrows(UsageException.class, () -> configure("--cards", "abc"));
        assertThrows(UsageException.class, () -> configure("--art-sizes", "max"),
                "art is always max size; the option is gone");
        assertThrows(UsageException.class, () -> configure("--locales", ""));
    }

    @Test
    void requiresAnExplicitSiteAndAnArtworkRootOnlyForArtwork() {
        var noSite = assertThrows(UsageException.class, () -> GrabberConfig.fromArgs(List.of("--data", "d.json")));
        assertTrue(noSite.getMessage().contains("--base-url"));
        var site = List.of("--data", "d.json", "--base-url", FakeTavernSite.CANONICAL_URL);
        var noArtRoot = assertThrows(UsageException.class, () -> GrabberConfig.fromArgs(site));
        assertTrue(noArtRoot.getMessage().contains("--art-root"));

        var premiumOnly = new ArrayList<>(site);
        premiumOnly.addAll(List.of("--kinds", "premium"));
        var config = GrabberConfig.fromArgs(premiumOnly);
        assertTrue(config.urls().artRoot().isEmpty());
        assertEquals(Set.of("cards.example"), config.urls().hosts());
    }

    @Test
    void refusesInvalidSiteOriginsAndArtworkPaths() {
        for (var base : List.of("not-a-url", "ftp://cards.example", "https://user@cards.example",
                "https://cards.example/?variant=a", "http://[")) {
            var failure = assertThrows(UsageException.class, () -> GrabberConfig.fromArgs(List.of("--data", "d.json",
                    "--base-url", base, "--kinds", "premium")));
            assertTrue(failure.getMessage().contains("--base-url"));
        }
        var badCanonical = assertThrows(UsageException.class,
                () -> configure("--canonical-url", "https://cards.example/some/path"));
        assertTrue(badCanonical.getMessage().contains("--canonical-url"));
        for (var artRoot : List.of("image/cards", "//elsewhere.example/art", "/images?limit=1", "/images#section")) {
            var failure = assertThrows(UsageException.class, () -> GrabberConfig.fromArgs(List.of("--data", "d.json",
                    "--base-url", FakeTavernSite.CANONICAL_URL, "--art-root", artRoot)));
            assertTrue(failure.getMessage().contains("--art-root"));
        }
    }

    @Test
    void premiumAudioAndCardBacksAreOnByDefault() {
        var config = configure();

        assertTrue(config.wants(AssetKind.PREMIUM));
        assertTrue(config.wants(AssetKind.AUDIO));
        assertTrue(config.wants(AssetKind.CARDBACK));
        assertTrue(GrabberConfig.usage().contains("premium videos and voice lines included"));
    }

    private static GrabberConfig configure(String... extra) {
        var args = new ArrayList<>(List.of("--data", "d.json", "--base-url", FakeTavernSite.CANONICAL_URL,
                "--art-root", FakeTavernSite.ART_ROOT));
        args.addAll(List.of(extra));
        return GrabberConfig.fromArgs(args);
    }
}
