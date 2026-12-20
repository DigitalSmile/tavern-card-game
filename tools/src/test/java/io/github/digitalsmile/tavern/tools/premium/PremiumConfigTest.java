package io.github.digitalsmile.tavern.tools.premium;

import io.github.digitalsmile.tavern.tools.common.UsageException;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PremiumConfigTest {

    @Test
    void defaultsBakeEveryCardIntoTheDump() {
        var config = PremiumConfig.fromArgs(List.of());
        assertEquals(Path.of("dump"), config.dump());
        assertEquals(Path.of("dump", "premium-baked"), config.out());
        assertTrue(config.cards().isEmpty());
        assertEquals("ffmpeg", config.ffmpeg());
        assertTrue(config.align());
        assertFalse(config.faces());
        assertFalse(config.force());
        assertFalse(config.realign());
        assertTrue(config.jobs() >= 1);
    }

    @Test
    void optionsAndFlags() {
        var config = PremiumConfig.fromArgs(List.of("--dump", "d", "--cards", "1, 2", "--limit", "5", "--jobs", "3",
                "--ffmpeg", "/opt/ffmpeg", "--force", "--no-align", "--faces"));
        assertEquals(Path.of("d", "premium-baked"), config.out());
        assertEquals(Set.of(1, 2), config.cards());
        assertEquals(5, config.limit());
        assertEquals(3, config.jobs());
        assertEquals("/opt/ffmpeg", config.ffmpeg());
        assertTrue(config.force());
        assertFalse(config.align());
        assertTrue(config.faces());
        assertTrue(PremiumConfig.fromArgs(List.of("--realign")).realign());
    }

    @Test
    void badValuesAreUsageErrors() {
        assertThrows(UsageException.class, () -> PremiumConfig.fromArgs(List.of("--jobs", "0")));
        assertThrows(UsageException.class, () -> PremiumConfig.fromArgs(List.of("--limit", "-1")));
        assertThrows(UsageException.class, () -> PremiumConfig.fromArgs(List.of("--cards", "ciri")));
        assertThrows(UsageException.class, () -> PremiumConfig.fromArgs(List.of("--speed", "max")));
        assertThrows(UsageException.class, () -> PremiumConfig.fromArgs(List.of("--realign", "--no-align")));
    }
}
