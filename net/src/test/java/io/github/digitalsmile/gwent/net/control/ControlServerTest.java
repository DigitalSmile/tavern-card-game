package io.github.digitalsmile.gwent.net.control;

import io.github.digitalsmile.gwent.host.fixture.Eventually;
import io.github.digitalsmile.gwent.net.client.RefusedException;
import io.github.digitalsmile.gwent.net.fixture.SeenLobbies;
import io.github.digitalsmile.gwent.net.fixture.ManualClock;
import io.github.digitalsmile.gwent.net.fixture.Tables;
import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.LobbyCode;
import io.github.digitalsmile.gwent.net.lobby.client.LobbyClient;
import io.github.digitalsmile.gwent.net.protocol.Identity;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A dedicated host's control channel (ADR 0201).
@Tag("data")
class ControlServerTest {

    private static final String KEY = "a key of the host's";
    private static final GameSetup SETUP = GameSetup.series(Mode.CLASSIC, SeriesFormat.BO1);

    private final Identity ann = Identity.create("Ann");
    private final List<AutoCloseable> open = new ArrayList<>();

    @AfterEach
    void closeAll() throws Exception {
        for (var closeable : open.reversed()) {
            closeable.close();
        }
    }

    private ControlServer server(int maxGames) throws IOException {
        var server = ControlServer.builder(Tables.engine(), DeckPool.standard(), RuleSet.STANDARD, KEY)
                .cards(Tables.FINGERPRINT).maxGames(maxGames).start();
        open.add(server);
        return server;
    }

    private ControlClient control(ControlServer server, String key) throws IOException {
        var client = ControlClient.connect(Tables.joining(server.address(), ann), key);
        open.add(client);
        return client;
    }

    private static <T> T await(CompletableFuture<T> future) throws Exception {
        return future.get(Tables.SECONDS, TimeUnit.SECONDS);
    }

    @Test
    void theHostsClientHostsAGameItOwns() throws Exception {
        var server = server(2);
        var hosted = await(control(server, KEY).host(SETUP));
        assertTrue(hosted.open());
        assertEquals(1, server.games().size());
        var game = server.games().getFirst();
        assertEquals(game.address().getPort(), hosted.port());
        assertEquals(game.address(), LobbyCode.parse(hosted.code().orElseThrow()));
        // its owner is the controller: Ann starts it from the stands
        var views = new SeenLobbies();
        var watching = LobbyClient.watch(Tables.joining(game.address(), ann), views);
        open.add(watching);
        assertEquals(-1, await(watching.entered()).you());
    }

    @Test
    void theCodeNamesTheSharedHost() throws Exception {
        var server = ControlServer.builder(Tables.engine(), DeckPool.standard(), RuleSet.STANDARD, KEY)
                .cards(Tables.FINGERPRINT).shared(InetAddress.getByName("192.168.7.40")).start();
        open.add(server);
        var hosted = await(control(server, KEY).host(SETUP));
        assertEquals(new InetSocketAddress(InetAddress.getByName("192.168.7.40"), hosted.port()),
                LobbyCode.parse(hosted.code().orElseThrow()));
    }

    @Test
    void aWrongKeyEndsTheConnection() throws Exception {
        var server = server(2);
        var failure = assertThrows(ExecutionException.class, () -> await(control(server, "not the key").host(SETUP)));
        assertInstanceOf(RefusedException.class, failure.getCause());
        assertTrue(server.games().isEmpty());
    }

    @Test
    void theHostRunsAtMostItsGames() throws Exception {
        var server = server(1);
        var client = control(server, KEY);
        await(client.host(SETUP));
        assertInstanceOf(RefusedException.class, assertThrows(ExecutionException.class, () -> await(client.host(SETUP)))
                .getCause());
    }

    @Test
    void aGameNobodyIsInClosesItselfAndFreesItsPlace() throws Exception {
        var grace = Duration.ofMinutes(2);
        var clock = new ManualClock();
        var server = ControlServer.builder(Tables.engine(), DeckPool.standard(), RuleSet.STANDARD, KEY)
                .cards(Tables.FINGERPRINT).maxGames(1).lobbies(lobby -> lobby.grace(grace).clock(clock)).start();
        open.add(server);
        var client = control(server, KEY);
        await(client.host(SETUP));
        var game = server.games().getFirst();
        // Ann looks in and leaves: the lobby is empty again
        var watching = LobbyClient.watch(Tables.joining(game.address(), ann), new SeenLobbies());
        await(watching.entered());
        watching.close();

        // the grace passes on the test's clock (ADR 0209)
        Eventually.until(() -> {
            clock.advance(grace);
            return game.closed().isDone();
        }, "the empty game closed");

        // the control channel hears of it on its own thread
        Eventually.until(() -> server.games().isEmpty(), "the game's place freed");
        assertTrue(await(client.host(SETUP)).open(), "its place is free again");
    }

    @Test
    void aGameIsClosedByItsPort() throws Exception {
        var server = server(2);
        var client = control(server, KEY);
        var hosted = await(client.host(SETUP));
        var closed = await(client.closeGame(hosted.port()));
        assertFalse(closed.open());
        assertTrue(server.games().isEmpty());
        assertThrows(IOException.class, () -> LobbyClient.join(Tables.joining(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), hosted.port()), ann), new SeenLobbies()));
    }

    @Test
    void aShortKeyIsNoKey() {
        assertThrows(IllegalArgumentException.class,
                () -> ControlServer.builder(Tables.engine(), DeckPool.standard(), RuleSet.STANDARD, "short"));
    }
}
