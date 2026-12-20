package io.github.digitalsmile.tavern.net.control;

import io.github.digitalsmile.tavern.host.fixture.Eventually;
import io.github.digitalsmile.tavern.net.client.RefusedException;
import io.github.digitalsmile.tavern.net.fixture.SeenLobbies;
import io.github.digitalsmile.tavern.net.fixture.ManualClock;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.CharacterPick;
import io.github.digitalsmile.tavern.net.lobby.EntrantView;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyCode;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.client.LobbyClient;
import io.github.digitalsmile.tavern.net.lobby.save.FileGameStore;
import io.github.digitalsmile.tavern.net.lobby.save.SavedGame;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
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

    @Test
    void aHostThatKeepsGamesReopensAPausedOneForItsOwnerAlone(@TempDir Path directory) throws Exception {
        // ADR 0232: a Classic league of Ann, Bob and Josta paused before its first Series
        var store = new FileGameStore(directory);
        var pool = DeckPool.standard();
        var setup = GameSetup.cup(Mode.CLASSIC, BracketKind.LEAGUE, 3, SeriesFormat.BO1)
                .withCharacters(List.of(new CharacterPick.Named("josta")));
        var bob = Identity.create("Bob");
        var siege = SavedGame.Deck.of(pool.find("nr-siege").orElseThrow());
        var knights = SavedGame.Deck.of(pool.find("ng-knights").orElseThrow());
        var saved = new SavedGame(UUID.randomUUID(), setup, ann.id(), List.of(
                new SavedGame.Person(ann.id(), "Ann", 1000, List.of(siege)),
                new SavedGame.Person(bob.id(), "Bob", 1000, List.of(knights))),
                List.of("josta"), new SavedGame.Cup(5, List.of("josta", "person-0", "person-1", "bye"), List.of(),
                Optional.empty(), List.of(), List.of(), List.of(), List.of()));
        var name = store.save(saved);
        var server = ControlServer.builder(Tables.engine(), pool, RuleSet.STANDARD, KEY).cards(Tables.FINGERPRINT)
                .store(store).start();
        open.add(server);
        // another owner, and a game the host does not keep, are refused
        var bobs = ControlClient.connect(Tables.joining(server.address(), bob), KEY);
        open.add(bobs);
        var other = assertThrows(ExecutionException.class, () -> await(bobs.loadGame(name)));
        assertInstanceOf(RefusedException.class, other.getCause());
        var anns = control(server, KEY);
        var none = assertThrows(ExecutionException.class, () -> await(anns.loadGame(UUID.randomUUID().toString())));
        assertInstanceOf(RefusedException.class, none.getCause());
        // Ann reopens it: its people are listed, away until they rejoin
        var hosted = await(anns.loadGame(name));
        assertTrue(hosted.open());
        var game = server.games().getFirst();
        assertEquals(saved.id(), game.id());
        var views = new SeenLobbies();
        var annIn = LobbyClient.join(Tables.joining(game.address(), ann), views);
        open.add(annIn);
        var lobby = views.await(view -> view.phase() == LobbyPhase.PAUSED && view.entrants().size() == 3);
        assertEquals(List.of("Ann", "Bob", "Josta"), lobby.entrants().stream().map(EntrantView::name).toList());
        assertTrue(lobby.entrants().get(0).present());
        assertFalse(lobby.entrants().get(1).present());
    }
}
