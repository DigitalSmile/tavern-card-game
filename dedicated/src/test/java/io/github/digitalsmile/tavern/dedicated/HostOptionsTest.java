package io.github.digitalsmile.tavern.dedicated;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HostOptionsTest {

    @Test
    void theDefaults() {
        var options = HostOptions.parse(List.of());
        assertEquals(HostOptions.PORT, options.port());
        assertEquals("0.0.0.0", options.bind());
        assertEquals(Optional.empty(), options.key());
        assertEquals(Optional.empty(), options.tls());
        assertEquals(HostOptions.MAX_GAMES, options.maxGames());
        assertEquals(Optional.empty(), options.saves(), "a host keeps no games unless told where");
    }

    @Test
    void everyArgument() {
        var options = HostOptions.parse(List.of("--port=9000", "--bind=127.0.0.1", "--shared=203.0.113.5",
                "--key=a-long-key", "--tls=host.p12", "--password=secret", "--data=/tmp/data.json", "--max-games=3",
                "--saves=/tmp/games"));
        assertEquals(new HostOptions(9000, "127.0.0.1", Optional.of("203.0.113.5"), Optional.of("a-long-key"),
                Optional.of(Path.of("host.p12")), Optional.of("secret"), Optional.of(Path.of("/tmp/data.json")), 3,
                Optional.of(Path.of("/tmp/games"))), options);
    }

    @Test
    void whatIsNotAnArgument() {
        assertThrows(IllegalArgumentException.class, () -> HostOptions.parse(List.of("--port")));
        assertThrows(IllegalArgumentException.class, () -> HostOptions.parse(List.of("port=1")));
        assertThrows(IllegalArgumentException.class, () -> HostOptions.parse(List.of("--colour=red")));
        assertThrows(IllegalArgumentException.class, () -> HostOptions.parse(List.of("--port=many")));
        assertThrows(IllegalArgumentException.class, () -> HostOptions.parse(List.of("--port=70000")));
        assertThrows(IllegalArgumentException.class, () -> HostOptions.parse(List.of("--tls=host.p12")));
        assertThrows(IllegalArgumentException.class, () -> HostOptions.parse(List.of("--max-games=0")));
        assertThrows(IllegalArgumentException.class, () -> HostOptions.parse(List.of("--key=")));
    }
}
