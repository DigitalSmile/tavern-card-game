package io.github.digitalsmile.tavern.tools.atlas;

import io.github.digitalsmile.tavern.tools.common.UsageException;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AtlasConfigTest {

    @Test
    void defaults() {
        var config = AtlasConfig.fromArgs(List.of());
        assertEquals(Path.of("dump"), config.dump());
        assertEquals(Path.of("dump", "atlas"), config.out());
        assertEquals(4096, config.pageSize());
        assertEquals(2, config.gutter());
    }

    @Test
    void theOutputFollowsTheDumpUnlessGiven() {
        assertEquals(Path.of("/d/atlas"), AtlasConfig.fromArgs(List.of("--dump", "/d")).out());
        assertEquals(Path.of("/o"), AtlasConfig.fromArgs(List.of("--dump", "/d", "--out", "/o")).out());
    }

    @Test
    void pageSizeIsAPowerOfTwoAndTheGutterSmall() {
        assertEquals(2048, AtlasConfig.fromArgs(List.of("--page-size", "2048")).pageSize());
        assertThrows(UsageException.class, () -> AtlasConfig.fromArgs(List.of("--page-size", "3000")));
        assertThrows(UsageException.class, () -> AtlasConfig.fromArgs(List.of("--page-size", "32")));
        assertThrows(UsageException.class, () -> AtlasConfig.fromArgs(List.of("--gutter", "-1")));
        assertThrows(UsageException.class, () -> AtlasConfig.fromArgs(List.of("--gutter", "17")));
    }
}
