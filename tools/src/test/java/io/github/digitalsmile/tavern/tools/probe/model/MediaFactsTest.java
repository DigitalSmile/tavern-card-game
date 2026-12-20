package io.github.digitalsmile.tavern.tools.probe.model;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;

class MediaFactsTest {

    @Test
    void rejectsNegativeSizes() {
        assertThrows(IllegalArgumentException.class,
                () -> new MediaFacts(Path.of("x"), -1, Optional.empty(), Optional.empty(), Optional.empty()));
    }
}
