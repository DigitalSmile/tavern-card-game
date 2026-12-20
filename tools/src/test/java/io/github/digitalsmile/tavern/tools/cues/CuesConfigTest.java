package io.github.digitalsmile.tavern.tools.cues;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CuesConfigTest {

    @Test
    void defaultsFollowTheDump() {
        var config = CuesConfig.fromArgs(List.of("--dump", "/d"));
        assertEquals(Optional.empty(), config.map());
        assertEquals(Path.of("/d/audio-pack"), config.pack());
        assertEquals(Path.of("/d"), config.dump());
    }

    @Test
    void everythingCanBeGiven() {
        var config = CuesConfig.fromArgs(List.of("--map", "m.json", "--pack", "/p", "--dump", "/d", "--data", "data.json"));
        assertEquals(Optional.of(Path.of("m.json")), config.map());
        assertEquals(Path.of("/p"), config.pack());
        assertEquals(Optional.of(Path.of("data.json")), config.data());
    }
}
