package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.host.fixture.Eventually;
import io.github.digitalsmile.tavern.net.fixture.ManualClock;
import io.github.digitalsmile.tavern.net.fixture.ScriptedLobbyPlayer;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.EntrantView;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.client.LobbyClient;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Predefined;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesStep;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A Series between a lobby's two people (ADR 0200).
@Tag("data")
class SeriesHostTest {

    private static final List<DeckChoice> ANNS = List.of(new Predefined("nr-siege"), new Predefined("ng-knights"),
            new Predefined("sk-alchemy"), new Predefined("st-elves"));
    private static final List<DeckChoice> BOBS = List.of(new Predefined("mo-carapace"), new Predefined("st-dwarves"),
            new Predefined("ng-control"), new Predefined("nr-shields"));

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

    /// The lobbies' time: it passes only where a test moves it (ADR 0209).
    private final ManualClock clock = new ManualClock();

    private LobbyServer lobby(GameSetup setup, Duration showUp) throws IOException {
        var server = LobbyServer.builder(setup, Tables.engine(), DeckPool.standard(), RuleSet.STANDARD, ann.id())
                .cards(Tables.FINGERPRINT).seed(17).verifyViews(true).showUp(showUp)
                .choiceTime(Duration.ofMillis(200)).clock(clock).start();
        open.add(server);
        return server;
    }

    private LobbyClient join(LobbyServer server, Identity who, int rating, ScriptedLobbyPlayer player)
            throws IOException {
        var client = LobbyClient.join(Tables.joining(server.address(), who), rating, player, player);
        player.attach(client);
        open.add(client);
        return client;
    }

    /// Both in, ready, started and their Lineups in.
    private void gather(LobbyServer server, LobbyClient a, ScriptedLobbyPlayer annPlays, LobbyClient b)
            throws Exception {
        annPlays.lobby.await(view -> view.entrants().size() == 2);
        a.ready(true);
        b.ready(true);
        annPlays.lobby.await(view -> view.entrants().size() == 2 && view.entrants().stream().allMatch(EntrantView::ready));
        a.start();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
        assertEquals(List.of(), await(a.submit(ANNS)));
        assertEquals(List.of(), await(b.submit(BOBS)));
        await(server.lineups());
    }

    @Test
    void aBestOfFiveIsPlayedThroughBansPicksAndMatches() throws Exception {
        var server = lobby(GameSetup.series(Mode.CLASSIC, SeriesFormat.BO5), Duration.ofSeconds(30));
        var annPlays = new ScriptedLobbyPlayer(1);
        var bobPlays = new ScriptedLobbyPlayer(2);
        var a = join(server, ann, 1000, annPlays);
        var b = join(server, bob, 1200, bobPlays);
        gather(server, a, annPlays, b);
        var result = await(server.series(0));
        annPlays.awaitOver();
        bobPlays.awaitOver();
        // then someone won three Matches, each with another deck, and both kept every replay and Score
        var winner = result.winner().orElseThrow();
        assertEquals(3, result.matches().stream().filter(match -> match.winner().equals(Optional.of(winner))).count());
        assertEquals(new Pair<>(0, 0), result.forfeits());
        assertEquals(result.replays(), annPlays.replays);
        assertEquals(result.replays(), bobPlays.replays);
        assertEquals(result.matches().size(), annPlays.scores.size());
        assertEquals(result.matches().size(), bobPlays.scores.size());
        // the Bans: one deck of each Lineup, never played
        var last = annPlays.series.getLast();
        assertEquals(SeriesStep.OVER, last.step());
        assertEquals(1, last.banned().a().size());
        assertEquals(1, last.banned().b().size());
        assertTrue(result.matches().stream().noneMatch(match -> last.banned().a().contains(match.deckA())));
        // the ratings moved by the Matches, and the lobby shows them
        var annsLast = annPlays.scores.getLast().ratingAfter();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.OVER && view.entrants().getFirst().rating() == annsLast);
    }

    @Test
    void theFirstScoreHasTheFactorOfTheRatings() throws Exception {
        var server = lobby(GameSetup.series(Mode.CLASSIC, SeriesFormat.BO1), Duration.ofSeconds(30));
        var annPlays = new ScriptedLobbyPlayer(3);
        var bobPlays = new ScriptedLobbyPlayer(4);
        var a = join(server, ann, 1000, annPlays);
        var b = join(server, bob, 1200, bobPlays);
        annPlays.lobby.await(view -> view.entrants().size() == 2);
        a.ready(true);
        b.ready(true);
        annPlays.lobby.await(view -> view.entrants().size() == 2 && view.entrants().stream().allMatch(EntrantView::ready));
        a.start();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
        await(a.submit(ANNS.subList(0, 1)));
        await(b.submit(BOBS.subList(0, 1)));
        await(server.series(0));
        annPlays.awaitOver();
        bobPlays.awaitOver();
        // 200 points apart: E = 2 × (1 − p)
        double p = 1 / (1 + Math.sqrt(10));
        var anns = annPlays.scores.getFirst();
        assertEquals(1000, anns.ratingBefore());
        assertEquals(Math.round(200 * (1 - p)), anns.factorPercent());
        assertEquals(Math.round(200 * p), bobPlays.scores.getFirst().factorPercent());
        assertEquals(anns.ratingBefore() - anns.ratingAfter(),
                bobPlays.scores.getFirst().ratingAfter() - bobPlays.scores.getFirst().ratingBefore());
    }

    @Test
    void twoForfeitsLoseTheSeries() throws Exception {
        var server = lobby(GameSetup.series(Mode.CLASSIC, SeriesFormat.BO5), Duration.ofMillis(300));
        var annPlays = new ScriptedLobbyPlayer(5);
        var bobPlays = new ScriptedLobbyPlayer(6);
        var a = join(server, ann, 900, annPlays);
        var b = join(server, bob, 900, bobPlays);
        gather(server, a, annPlays, b);
        // Bob is gone before the first Match is called, and stays away
        bobPlays.series.clear();
        b.close();
        // each Match is called and Bob does not show up in its time
        Eventually.until(() -> {
            clock.advance(Duration.ofMillis(300));
            return server.series(0).isDone();
        }, "the Series lost by two forfeits");
        var result = await(server.series(0));
        assertEquals(Optional.of(Side.A), result.winner());
        assertEquals(new Pair<>(0, 2), result.forfeits());
        assertEquals(2, result.matches().size());
        assertTrue(result.matches().stream().allMatch(match -> match.forfeit() && match.winner().equals(Optional.of(Side.A))));
    }

    @Test
    void anotherSeriesWithTheSameLineups() throws Exception {
        var server = lobby(GameSetup.series(Mode.CLASSIC, SeriesFormat.BO1), Duration.ofSeconds(30));
        var annPlays = new ScriptedLobbyPlayer(7);
        var bobPlays = new ScriptedLobbyPlayer(8);
        var a = join(server, ann, 900, annPlays);
        var b = join(server, bob, 900, bobPlays);
        annPlays.lobby.await(view -> view.entrants().size() == 2);
        a.ready(true);
        b.ready(true);
        annPlays.lobby.await(view -> view.entrants().size() == 2 && view.entrants().stream().allMatch(EntrantView::ready));
        a.start();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
        await(a.submit(ANNS.subList(0, 1)));
        await(b.submit(BOBS.subList(0, 1)));
        await(server.series(0));
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.OVER);
        a.again(true);
        b.again(true);
        var second = await(server.series(1));
        assertEquals(1, second.matches().size());
        assertEquals("nr-siege", second.matches().getFirst().deckA());
        // and then new Lineups: back to the Deck phase
        a.again(false);
        b.again(true);
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.DECKS && view.entrants().stream().noneMatch(EntrantView::lineup));
    }
}
