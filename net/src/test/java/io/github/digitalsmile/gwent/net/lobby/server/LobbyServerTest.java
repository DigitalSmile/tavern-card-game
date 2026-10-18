package io.github.digitalsmile.gwent.net.lobby.server;

import io.github.digitalsmile.gwent.host.fixture.Eventually;
import io.github.digitalsmile.gwent.net.client.RefusedException;
import io.github.digitalsmile.gwent.net.fixture.SeenLobbies;
import io.github.digitalsmile.gwent.net.fixture.ManualClock;
import io.github.digitalsmile.gwent.net.fixture.RawClient;
import io.github.digitalsmile.gwent.net.fixture.Tables;
import io.github.digitalsmile.gwent.net.lobby.EntrantView;
import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.LobbyCode;
import io.github.digitalsmile.gwent.net.lobby.LobbyPhase;
import io.github.digitalsmile.gwent.net.lobby.MultiplayerRules;
import io.github.digitalsmile.gwent.net.lobby.client.LobbyClient;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice.Predefined;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.WrongCount;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.gwent.net.protocol.Identity;
import io.github.digitalsmile.gwent.net.protocol.Protocol;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class LobbyServerTest {

    private static final SeriesFormat BO3_ONE_BAN = new SeriesFormat(3, 3, 1);
    private static final List<DeckChoice> ANNS = List.of(new Predefined("nr-siege"), new Predefined("ng-knights"),
            new Predefined("sk-alchemy"));
    private static final List<DeckChoice> BOBS = List.of(new Predefined("mo-carapace"), new Predefined("st-elves"),
            new Predefined("ng-control"));

    private final Identity ann = Identity.create("Ann");
    private final Identity bob = Identity.create("Bob");
    private final List<AutoCloseable> open = new ArrayList<>();

    @AfterEach
    void closeAll() throws Exception {
        for (var closeable : open.reversed()) {
            closeable.close();
        }
    }

    /// The lobbies' time: it passes only where a test moves it (ADR 0209).
    private final ManualClock clock = new ManualClock();

    private LobbyServer lobby(GameSetup setup) throws IOException {
        var server = LobbyServer.builder(setup, Tables.engine(), DeckPool.standard(), RuleSet.STANDARD, ann.id())
                .cards(Tables.FINGERPRINT).clock(clock).start();
        open.add(server);
        return server;
    }

    private LobbyServer lobby() throws IOException {
        return lobby(GameSetup.series(Mode.CLASSIC, BO3_ONE_BAN));
    }

    private LobbyClient join(LobbyServer server, Identity who, SeenLobbies views) throws IOException {
        var client = LobbyClient.join(Tables.joining(server.address(), who), views);
        open.add(client);
        return client;
    }

    private static <T> T await(CompletableFuture<T> future) throws Exception {
        return future.get(Tables.SECONDS, TimeUnit.SECONDS);
    }

    /// Ann and Bob in a lobby, both ready, Ann started it: the Deck phase.
    private record Two(LobbyServer server, LobbyClient a, SeenLobbies annSees, LobbyClient b, SeenLobbies bobSees) {
    }

    private Two decks(GameSetup setup) throws Exception {
        var server = lobby(setup);
        var annSees = new SeenLobbies();
        var bobSees = new SeenLobbies();
        var a = join(server, ann, annSees);
        var b = join(server, bob, bobSees);
        annSees.await(view -> view.entrants().size() == 2);
        // one after the other, so everyone sees the same steps
        a.ready(true);
        bobSees.await(view -> view.entrants().getFirst().ready());
        b.ready(true);
        annSees.await(view -> view.entrants().size() == 2 && view.entrants().stream().allMatch(EntrantView::ready));
        a.start();
        bobSees.await(view -> view.phase() == LobbyPhase.DECKS);
        return new Two(server, a, annSees, b, bobSees);
    }

    @Test
    void peopleGatherAndTheOwnerStartsWhenAllAreReady() throws Exception {
        var server = lobby();
        var annSees = new SeenLobbies();
        var bobSees = new SeenLobbies();
        var a = join(server, ann, annSees);
        var first = await(a.entered());
        assertEquals(LobbyPhase.GATHERING, first.phase());
        assertEquals(List.of(new EntrantView("Ann", true, true, false, false, 900, Optional.empty())), first.entrants());
        assertEquals(0, first.you());
        assertEquals(server.code(), first.code());
        var b = join(server, bob, bobSees);
        var both = bobSees.await(view -> view.entrants().size() == 2);
        assertEquals(1, both.you());
        assertEquals(new EntrantView("Bob", false, true, false, false, 900, Optional.empty()), both.entrants().get(1));
        // nobody starts before everyone is ready, and only the owner starts
        a.start();
        a.ready(true);
        b.ready(true);
        annSees.await(view -> view.entrants().size() == 2 && view.entrants().stream().allMatch(EntrantView::ready));
        bobSees.await(view -> view.entrants().size() == 2 && view.entrants().stream().allMatch(EntrantView::ready));
        int before = bobSees.seen.size();
        b.start();
        // the lobby answers a start it refuses with the lobby as it stands
        Eventually.until(() -> bobSees.seen.size() > before, "the lobby's answer to Bob's start");
        assertEquals(LobbyPhase.GATHERING, bobSees.seen.getLast().phase());
        a.start();
        var decks = bobSees.await(view -> view.phase() == LobbyPhase.DECKS);
        var left = decks.deckTimeLeft().orElseThrow();
        assertTrue(left.compareTo(GameSetup.DECK_TIMER) <= 0 && left.compareTo(Duration.ofMinutes(4)) > 0, left.toString());
    }

    @Test
    void theCodeLeadsToTheLobby() throws Exception {
        var server = lobby();
        var address = LobbyCode.parse(server.code().orElseThrow());
        assertEquals(server.address(), address);
    }

    @Test
    void aFullLobbyOrAStartedGameTakesNobodyNew() throws Exception {
        var two = decks(GameSetup.series(Mode.CLASSIC, BO3_ONE_BAN));
        var late = join(two.server(), Identity.create("Cid"), new SeenLobbies());
        assertInstanceOf(RefusedException.class, assertThrows(ExecutionException.class, () -> await(late.entered())).getCause());
    }

    @Test
    void someoneWhoLeavesBeforeTheStartFreesTheirPlace() throws Exception {
        var server = lobby();
        var annSees = new SeenLobbies();
        join(server, ann, annSees);
        var b = join(server, bob, new SeenLobbies());
        annSees.await(view -> view.entrants().size() == 2);
        b.close();
        annSees.await(view -> view.entrants().size() == 1);
        var cid = join(server, Identity.create("Cid"), new SeenLobbies());
        assertEquals("Cid", await(cid.entered()).entrants().get(1).name());
    }

    @Test
    void theLineupsAreCheckedAndKeptHidden() throws Exception {
        var two = decks(GameSetup.series(Mode.CLASSIC, BO3_ONE_BAN));
        // a refused Lineup says why
        assertEquals(List.of(new WrongCount(1, 3)), await(two.a().submit(ANNS.subList(0, 1))));
        assertEquals(List.of(), await(two.a().submit(ANNS)));
        var seen = two.bobSees().await(view -> view.entrants().getFirst().lineup());
        assertEquals(LobbyPhase.DECKS, seen.phase());
        assertFalse(seen.entrants().get(1).lineup());
        assertEquals(List.of(), await(two.b().submit(BOBS)));
        var lineups = await(two.server().lineups());
        assertEquals(List.of("nr-siege", "ng-knights", "sk-alchemy"), ids(lineups.get(0).decks()));
        assertEquals(List.of("mo-carapace", "st-elves", "ng-control"), ids(lineups.get(1).decks()));
        two.annSees().await(view -> view.phase() == LobbyPhase.PLAYING);
    }

    @Test
    void whatOthersSeeDoesNotDependOnTheDecks() throws Exception {
        var one = bobsViewsWhileAnnBuilds(ANNS);
        var other = bobsViewsWhileAnnBuilds(List.of(new Predefined("mo-relicts"), new Predefined("st-dwarves"),
                new Predefined("sk-fury")));
        assertEquals(one, other);
    }

    private List<Object> bobsViewsWhileAnnBuilds(List<DeckChoice> hers) throws Exception {
        var two = decks(GameSetup.series(Mode.CLASSIC, BO3_ONE_BAN).withDeckTimer(Optional.empty()));
        await(two.a().submit(hers));
        two.bobSees().await(view -> view.entrants().getFirst().lineup());
        var views = new ArrayList<Object>();
        for (var view : two.bobSees().seen) {
            views.add(List.of(view.phase(), view.entrants(), view.you(), view.deckTimeLeft()));
        }
        return views;
    }

    @Test
    void whenTheDeckTimerRunsOutTheStarterDecksArePlayed() throws Exception {
        var timer = Duration.ofMinutes(3);
        var setup = GameSetup.series(Mode.MODERN, BO3_ONE_BAN).withDeckTimer(Optional.of(timer));
        var two = decks(setup);
        await(two.a().submit(ANNS));
        clock.advance(timer);
        var lineups = await(two.server().lineups());
        assertEquals(List.of("nr-siege", "ng-knights", "sk-alchemy"), ids(lineups.get(0).decks()));
        assertEquals(List.of("nr-starter", "ng-starter", "mo-starter"), ids(lineups.get(1).decks()));
    }

    @Test
    void someoneWhoLeavesTheDeckPhaseComesBackToTheirPlace() throws Exception {
        var two = decks(GameSetup.series(Mode.CLASSIC, BO3_ONE_BAN));
        two.b().close();
        two.annSees().await(view -> view.entrants().size() == 2 && !view.entrants().get(1).present());
        var back = new SeenLobbies();
        var b = join(two.server(), bob, back);
        var view = await(b.entered());
        assertEquals(1, view.you());
        assertEquals(LobbyPhase.DECKS, view.phase());
        assertEquals(List.of(), await(b.submit(BOBS)));
    }

    @Test
    void theOwnerMayStartFromTheStands() throws Exception {
        var server = LobbyServer.builder(GameSetup.series(Mode.CLASSIC, BO3_ONE_BAN), Tables.engine(),
                DeckPool.standard(), RuleSet.STANDARD, ann.id()).cards(Tables.FINGERPRINT).start();
        open.add(server);
        var host = LobbyClient.watch(Tables.joining(server.address(), ann), new SeenLobbies());
        open.add(host);
        assertEquals(-1, await(host.entered()).you());
        var bobSees = new SeenLobbies();
        var b = join(server, bob, bobSees);
        var cid = join(server, Identity.create("Cid"), new SeenLobbies());
        await(cid.entered());
        b.ready(true);
        cid.ready(true);
        bobSees.await(view -> view.entrants().size() == 2 && view.entrants().stream().allMatch(EntrantView::ready));
        host.start();
        bobSees.await(view -> view.phase() == LobbyPhase.DECKS);
    }

    @Test
    void aClientOfAnotherProtocolIsRefused() throws Exception {
        var server = lobby();
        try (var raw = new RawClient(server.address())) {
            raw.send(new Hello(Protocol.VERSION - 1, ann, Tables.FINGERPRINT, false));
            assertInstanceOf(Refused.class, raw.next().orElseThrow());
        }
    }

    @Test
    void theRunRuleSetComesLater() {
        var run = new GameSetup(Mode.MODERN, MultiplayerRules.RUN, 4, SeriesFormat.BO1,
                GameSetup.series(Mode.MODERN, SeriesFormat.BO1).timers(), Optional.empty(), OffFaction.FREE,
                BracketKind.KNOCKOUT, List.of());
        assertThrows(UnsupportedOperationException.class, () -> LobbyServer.builder(run, Tables.engine(),
                DeckPool.standard(), RuleSet.STANDARD, ann.id()).cards(Tables.FINGERPRINT).start());
    }

    private static List<String> ids(List<PredefinedDeck> decks) {
        return decks.stream().map(PredefinedDeck::id).toList();
    }
}
