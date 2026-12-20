package io.github.digitalsmile.tavern.net.transport;

import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.host.seat.RandomPlayer;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.net.client.MatchClient;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.net.server.MatchServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.net.ssl.SSLException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// A match under TLS, with a self-signed certificate made by the JDK's `keytool`.
@Tag("data")
class TlsTest {

    private static final char[] PASSWORD = "changeit".toCharArray();

    @TempDir
    static Path dir;

    @BeforeAll
    static void makeCertificates() throws Exception {
        for (var name : List.of("host", "stranger")) {
            keytool("-genkeypair", "-alias", name, "-keyalg", "EC", "-groupname", "secp256r1", "-dname", "CN=" + name,
                    "-validity", "2", "-storetype", "PKCS12", "-keystore", file(name + ".p12"), "-storepass", "changeit",
                    "-keypass", "changeit");
            keytool("-exportcert", "-alias", name, "-keystore", file(name + ".p12"), "-storepass", "changeit",
                    "-file", file(name + ".cer"));
            keytool("-importcert", "-noprompt", "-alias", name, "-file", file(name + ".cer"), "-storetype", "PKCS12",
                    "-keystore", file(name + "-trust.p12"), "-storepass", "changeit");
        }
    }

    private static String file(String name) {
        return dir.resolve(name).toString();
    }

    private static void keytool(String... args) throws IOException, InterruptedException {
        var command = new ArrayList<String>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "keytool").toString());
        command.addAll(List.of(args));
        var process = new ProcessBuilder(command).redirectErrorStream(true).start();
        var output = new String(process.getInputStream().readAllBytes());
        if (process.waitFor() != 0) {
            throw new IOException("keytool " + String.join(" ", args) + ": " + output);
        }
    }

    @Test
    void aMatchIsPlayedUnderTls() throws Exception {
        var host = Transport.tls(TlsContexts.server(dir.resolve("host.p12"), PASSWORD));
        var client = Transport.tls(TlsContexts.client(dir.resolve("host-trust.p12"), PASSWORD));
        try (var server = MatchServer.builder(Tables.engine(), Tables.setup(3)).remote(Seat.FIRST)
                .character(Seat.SECOND, new RandomAgent(4)).cards(Tables.FINGERPRINT).transport(host).start();
             var player = MatchClient.join(Tables.joining(client, server.address(), Identity.create("Ann")),
                     new RandomPlayer(5))) {
            assertEquals(Viewer.FIRST, player.welcome().get(Tables.SECONDS, TimeUnit.SECONDS));
            var replay = server.finished().get(Tables.SECONDS, TimeUnit.SECONDS);
            assertEquals(replay, player.replay().get(Tables.SECONDS, TimeUnit.SECONDS));
        }
    }

    @Test
    void aClientDoesNotTalkToAHostItDoesNotTrust() throws Exception {
        var host = Transport.tls(TlsContexts.server(dir.resolve("host.p12"), PASSWORD));
        var client = Transport.tls(TlsContexts.client(dir.resolve("stranger-trust.p12"), PASSWORD));
        try (var server = MatchServer.builder(Tables.engine(), Tables.setup(3)).remote(Seat.FIRST)
                .character(Seat.SECOND, new RandomAgent(4)).cards(Tables.FINGERPRINT).transport(host).start()) {
            assertThrows(SSLException.class, () -> MatchClient.join(
                    Tables.joining(client, server.address(), Identity.create("Ann")), new RandomPlayer(5)));
        }
    }
}
