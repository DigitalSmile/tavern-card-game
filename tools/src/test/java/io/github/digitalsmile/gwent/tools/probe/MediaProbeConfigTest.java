package io.github.digitalsmile.gwent.tools.probe;

import io.github.digitalsmile.gwent.tools.cli.UsageException;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MediaProbeConfigTest {

    @Test
    void defaultsPointAtTheGrabbedPremiumVideos() {
        var config = MediaProbeConfig.fromArgs(List.of());
        assertEquals(Path.of("dump", "premium"), config.dir());
        assertEquals(Path.of("dump", "probe", "premium.json"), config.out());
        assertEquals(List.of("mp4", "webm"), config.extensions());
        assertEquals(Duration.ofMillis(250), config.tolerance());
        assertTrue(config.concurrency() >= 1);
    }

    @Test
    void optionsOverrideDefaults() {
        var config = MediaProbeConfig.fromArgs(List.of("--dir", "d", "--out=o.json", "--extensions", "WEBM",
                "--tolerance-ms", "40", "--concurrency", "2"));
        assertEquals(new MediaProbeConfig(Path.of("d"), Path.of("o.json"), List.of("webm"), Duration.ofMillis(40), 2),
                config);
    }

    @Test
    void rejectsNonsense() {
        assertThrows(UsageException.class, () -> MediaProbeConfig.fromArgs(List.of("--extensions", ",")));
        assertThrows(UsageException.class, () -> MediaProbeConfig.fromArgs(List.of("--tolerance-ms", "-1")));
        assertThrows(UsageException.class, () -> MediaProbeConfig.fromArgs(List.of("--concurrency", "0")));
        assertThrows(UsageException.class, () -> MediaProbeConfig.fromArgs(List.of("--kinds", "x")));
    }
}
