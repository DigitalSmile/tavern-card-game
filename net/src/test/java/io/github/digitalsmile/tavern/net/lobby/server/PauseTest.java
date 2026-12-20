package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.net.client.RefusedException;
import io.github.digitalsmile.tavern.net.fixture.RunCards;
import io.github.digitalsmile.tavern.net.fixture.ScriptedLobbyPlayer;
import io.github.digitalsmile.tavern.net.fixture.SeenLobbies;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.CharacterPick;
import io.github.digitalsmile.tavern.net.lobby.EntrantView;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.client.LobbyClient;
import io.github.digitalsmile.tavern.net.lobby.save.SavedGame;
import io.github.digitalsmile.tavern.net.lobby.save.SavedGameCodec;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A hosted Cup paused between Matches, saved, and taken up in a lobby loaded from the save (game-flow 7.5,
/// ADR 0232).
@Tag("data")
class PauseTest {

    private static final GameSetup SETUP = GameSetup.run(BracketKind.LEAGUE, 3, new SeriesFormat(3, 2, 0))
            .withCharacters(List.of(new CharacterPick.Named("josta")));

    private final Identity ann = Identity.create("Ann");
    private final Identity bob = Identity.create("Bob");
    private final List<AutoCloseable> open = new ArrayList<>();

    @AfterEach
    void closeAll() throws Exception {
        for (var closeable : open.reversed()) {
            closeable.close();
        }
    }

    private static <T> T await(CompletableFuture<T> future) throws Exception {
        return future.get(Tables.SECONDS, TimeUnit.SECONDS);
    }

    private LobbyServer start(LobbyServer.Builder builder) throws IOException {
        var server = builder.cards(Tables.FINGERPRINT).seed(41).verifyViews(true).characters(0.02, null)
                .collectible(Tables.COLLECTIBLE).start();
        open.add(server);
        return server;
    }

    private LobbyClient join(LobbyServer server, Identity who, ScriptedLobbyPlayer player) throws IOException {
        var client = LobbyClient.join(Tables.joining(server.address(), who), 1000, player, player);
        player.attach(client);
        open.add(client);
        return client;
    }

    @Test
    void theOwnerPausesBetweenMatchesAndTheLoadedLobbyTakesTheCupUpForItsPeople() throws Exception {
        // given: a run league of Ann, Bob and Josta, Ann holding her first Series' Match
        var server = start(LobbyServer.builder(SETUP, Tables.engine(), DeckPool.standard(), RuleSet.STANDARD,
                ann.id()));
        var annPlays = new ScriptedLobbyPlayer(5);
        var bobPlays = new ScriptedLobbyPlayer(6);
        annPlays.holdIn(0);
        var a = join(server, ann, annPlays);
        var b = join(server, bob, bobPlays);
        annPlays.lobby.await(view -> view.entrants().size() == 3);
        a.ready(true);
        b.ready(true);
        annPlays.lobby.await(view -> view.entrants().stream().allMatch(EntrantView::ready));
        a.start();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
        assertEquals(List.of(), await(a.submit(List.of(RunCards.starting(SETUP, "nr-siege"),
                RunCards.starting(SETUP, "ng-knights")))));
        assertEquals(List.of(), await(b.submit(List.of(RunCards.starting(SETUP, "mo-carapace"),
                RunCards.starting(SETUP, "sk-alchemy")))));
        ScriptedLobbyPlayer.await(annPlays::holding, "Ann's Match held");

        // when: Ann pauses; the Match under way is played to its end first
        a.pause();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.PAUSING);
        assertTrue(!server.paused().isDone(), "not while a Match is under way");
        annPlays.release();
        var saved = await(server.paused());
        await(server.closed());
        ScriptedLobbyPlayer.await(() -> annPlays.pauses.size() == 1 && bobPlays.pauses.size() == 1,
                "both heard the pause");
        await(a.closed());
        await(b.closed());
        var cause = assertThrows(ExecutionException.class, () -> server.cup().get(1, TimeUnit.SECONDS)).getCause();
        assertInstanceOf(IllegalStateException.class, cause);

        // then: the save holds Ann's Series stopped after its first Match, and reads back from its file
        assertEquals(1, saved.cup().underway().size(), saved.cup().toString());
        var underway = saved.cup().underway().getFirst();
        assertEquals(1, underway.played().size());
        assertEquals(1, underway.replays().size());
        assertEquals(List.of("Ann", "Bob"), saved.people().stream().map(SavedGame.Person::name).toList());
        var codec = new SavedGameCodec();
        var file = codec.read(JsonReader.parse(JsonWriter.compact(codec.write(saved))));
        assertEquals(saved, file);

        // and: the lobby loaded from it lets only its people in, and goes on once both are back and ready
        var loaded = start(LobbyServer.resume(file, Tables.engine(), DeckPool.standard(), RuleSet.STANDARD));
        assertEquals(saved.id(), loaded.id());
        var cid = LobbyClient.join(Tables.joining(loaded.address(), Identity.create("Cid")), new SeenLobbies()::accept);
        open.add(cid);
        var refused = assertThrows(ExecutionException.class, () -> cid.entered().get(Tables.SECONDS, TimeUnit.SECONDS));
        assertInstanceOf(RefusedException.class, refused.getCause());
        var again = new ScriptedLobbyPlayer(7);
        var a2 = join(loaded, ann, again);
        var paused = again.lobby.await(view -> view.phase() == LobbyPhase.PAUSED && view.entrants().size() == 3);
        assertEquals(List.of("Ann", "Bob", "Josta"), paused.entrants().stream().map(EntrantView::name).toList());
        assertTrue(!paused.entrants().get(1).present(), "Bob is away until he rejoins");
        a2.ready(true);
        a2.start();
        var b2 = join(loaded, bob, bobPlays);
        again.lobby.await(view -> view.entrants().get(1).present());
        assertEquals(LobbyPhase.PAUSED, again.lobby.await(view -> view.entrants().get(0).ready()).phase(),
                "not before every person is ready");
        b2.ready(true);
        again.lobby.await(view -> view.entrants().stream().allMatch(EntrantView::ready));
        a2.start();
        var result = await(loaded.cup());

        // the Cup ends with the Series as saved and the cards as they stood
        assertEquals(3, result.cup().bracket().played().size());
        var resumed = result.people().entrySet().stream().filter(entry -> entry.getKey().round() == underway.round()
                && entry.getKey().slot() == underway.slot()).findFirst().orElseThrow().getValue();
        assertEquals(underway.played().getFirst(), resumed.matches().getFirst(), "its first Match kept");
        assertEquals(underway.replays().getFirst(), resumed.replays().getFirst());
        assertEquals(underway.escrow().orElseThrow(), resumed.escrow(), "its Stakes kept");
        saved.cup().ended().forEach(done -> assertTrue(result.people().containsValue(done.result())));
        var before = saved.cup().holdings().orElseThrow().entrants().values().stream()
                .mapToInt(holding -> holding.collection().unbound().size()).sum()
                + saved.cup().pot().stream().mapToInt(paid -> paid.stake().cards().size()).sum();
        assertEquals(before, result.holdings().orElseThrow().entrants().values().stream()
                .mapToInt(holding -> holding.collection().unbound().size()).sum(), "no card made or lost");
    }
}
