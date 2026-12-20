package io.github.digitalsmile.tavern.dedicated;

import io.github.digitalsmile.tavern.net.control.ControlClient;
import io.github.digitalsmile.tavern.net.fixture.OpenOneOnOne;
import io.github.digitalsmile.tavern.net.fixture.ScenarioFourChecks;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.net.transport.Transport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Game-flow's scenario 4, "Open 1×1", on a dedicated `tavern-host` (ADR 0201): Ann's client hosts the
/// game through the host's control channel and plays in it like Bob; the host's process holds every
/// Seat's state, neither client does.
@Tag("data")
class ScenarioFourOnTavernHostTest {

    @Test
    void openOneOnOneOnATavernHost() throws Exception {
        var printed = new ByteArrayOutputStream();
        var options = HostOptions.parse(List.of("--port=0", "--bind=127.0.0.1", "--key=the host's key"));
        try (var host = DedicatedHost.start(options, new PrintStream(printed, true, StandardCharsets.UTF_8),
                lobby -> lobby.verifyViews(true).grace(Duration.ofSeconds(60)))) {
            assertTrue(printed.toString(StandardCharsets.UTF_8).contains("control key the host's key"));
            var ann = Identity.create("Ann");
            var bob = Identity.create("Bob");
            try (var control = ControlClient.connect(Tables.joining(host.address(), ann), host.key())) {
                var hosted = control.host(OpenOneOnOne.SETUP).get(Tables.SECONDS, TimeUnit.SECONDS);
                var lobby = new InetSocketAddress(InetAddress.getLoopbackAddress(), hosted.port());
                var game = host.control().games().getFirst();
                var played = OpenOneOnOne.play(lobby, hosted.code().orElseThrow(), () -> game.series(0), ann, bob,
                        Transport.PLAIN);
                ScenarioFourChecks.check(played);
                assertEquals(1, host.control().games().size());
            }
        }
    }
}
