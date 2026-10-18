package io.github.digitalsmile.gwent.tools.grabber;

import io.github.digitalsmile.gwent.tools.common.UsageException;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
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
        var config = GrabberConfig.fromArgs(List.of("--data", "d.json"));

        assertEquals(EnumSet.allOf(AssetKind.class), EnumSet.copyOf(config.kinds()));
        assertEquals(List.of("en", "ru"), config.locales());
        assertEquals(List.of("jpg"), config.artFormats());
        assertEquals(List.of("mp4"), config.premiumFormats());
        assertEquals(Path.of("dump"), config.out());
        assertEquals(URI.create("https://gwent.one"), config.baseUrl());
        assertEquals(4, config.http().concurrency());
        assertEquals(Duration.ofMillis(200), config.http().requestInterval());
        assertFalse(config.force());
        assertFalse(config.dryRun());
        assertFalse(config.includeExcluded(), "the cards card-import drops are skipped");
    }

    @Test
    void parsesSelections() {
        var config = GrabberConfig.fromArgs(List.of("--data", "d.json", "--kinds", "art,audio", "--cards", "1,2",
                "--factions", "Nilfgaard,Northern Realms", "--limit", "3", "--force", "--dry-run", "--include-excluded"));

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
        assertThrows(UsageException.class, () -> GrabberConfig.fromArgs(List.of("--data", "d", "--kinds", "video")));
        assertThrows(UsageException.class, () -> GrabberConfig.fromArgs(List.of("--data", "d", "--cards", "abc")));
        assertThrows(UsageException.class, () -> GrabberConfig.fromArgs(List.of("--data", "d", "--art-sizes", "max")),
                "art is always max size; the option is gone");
        assertThrows(UsageException.class, () -> GrabberConfig.fromArgs(List.of("--data", "d", "--locales", "")));
    }

    @Test
    void premiumAudioAndCardBacksAreOnByDefault() {
        var config = GrabberConfig.fromArgs(List.of("--data", "d.json"));

        assertTrue(config.wants(AssetKind.PREMIUM));
        assertTrue(config.wants(AssetKind.AUDIO));
        assertTrue(config.wants(AssetKind.CARDBACK));
        assertTrue(GrabberConfig.usage().contains("premium videos and voice lines included"));
    }
}
