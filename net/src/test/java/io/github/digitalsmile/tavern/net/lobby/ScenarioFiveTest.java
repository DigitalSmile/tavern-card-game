package io.github.digitalsmile.tavern.net.lobby;

import io.github.digitalsmile.tavern.net.fixture.RunCards;
import io.github.digitalsmile.tavern.net.fixture.ScriptedLobbyPlayer;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.client.LobbyClient;
import io.github.digitalsmile.tavern.net.lobby.cup.CupResult;
import io.github.digitalsmile.tavern.net.lobby.cup.CupSeriesStatus;
import io.github.digitalsmile.tavern.net.lobby.cup.CupView;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck.Checked.Legal;
import io.github.digitalsmile.tavern.net.lobby.run.RunDeck;
import io.github.digitalsmile.tavern.net.lobby.save.FileGameStore;
import io.github.digitalsmile.tavern.net.lobby.server.LobbyServer;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.bracket.Placing;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.PotPayout;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Game-flow's scenario 5, "Multiplayer Run with Characters", headless on an embedded host (ADR 0232):
///
/// > The host sets up a Modern `run`: a league of six with four people and the Characters Raymond Maarloeve and
/// > Josta. Every person builds a starting deck from the Starter pool; the Characters' decks come from the Deck
/// > builder. Each entrant pays into the Pot, and the Run is kept on the host. Three Series run in parallel on
/// > three Match Hosts; the one between the two Characters runs headless. Each Series moves a Stake and raises the
/// > winner's Provision allowance. One person forfeits two Matches as a no-show and loses that Series. The host
/// > pauses and saves; the next day Load reopens the lobby and the people rejoin. Josta wins the league and picks
/// > first from the Pot; the runner-up and third place take the rest. The table lists Score and Cup bonus for
/// > people and Characters alike.
///
/// Who wins is the Matches' to decide; the test checks that the winner, whoever it is, picks first.
@Tag("slow")
@Tag("data")
class ScenarioFiveTest {

    private static final GameSetup SETUP = GameSetup.run(BracketKind.LEAGUE, 6, new SeriesFormat(3, 2, 0))
            .withCharacters(List.of(new CharacterPick.Named("raymond-maarloeve"), new CharacterPick.Named("josta")));
    /// Each person's two starting decks, around these archetypes.
    private static final List<List<String>> DECKS = List.of(List.of("nr-siege", "ng-knights"),
            List.of("mo-carapace", "sk-alchemy"), List.of("st-elves", "ng-control"),
            List.of("st-dwarves", "nr-shields"));
    /// How long an absent person is waited for: to show up, to come back, to stake, ban or pick.
    private static final Duration SHOW_UP = Duration.ofSeconds(2);

    private final List<Identity> people = List.of(Identity.create("Ann"), Identity.create("Bob"),
            Identity.create("Cid"), Identity.create("Dan"));
    private final List<AutoCloseable> open = new ArrayList<>();

    @AfterEach
    void closeAll() throws Exception {
        for (var closeable : open.reversed()) {
            closeable.close();
        }
    }

    private static <T> T await(CompletableFuture<T> future) throws Exception {
        return future.get(Tables.SECONDS * 3, TimeUnit.SECONDS);
    }

    private LobbyServer start(LobbyServer.Builder builder, FileGameStore store) throws IOException {
        var server = builder.cards(Tables.FINGERPRINT).seed(53).verifyViews(true).characters(0.02, null)
                .collectible(Tables.COLLECTIBLE).store(store).grace(SHOW_UP).showUp(SHOW_UP).choiceTime(SHOW_UP)
                .start();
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
    void aMultiplayerRunWithCharactersIsPausedSavedLoadedAndPlayedToItsEnd(@TempDir Path saves) throws Exception {
        // Ann hosts a run league of six; the four people build from the Starter pool and pay a band I card each
        var store = new FileGameStore(saves);
        var host = start(LobbyServer.builder(SETUP, Tables.engine(), DeckPool.standard(), RuleSet.STANDARD,
                people.getFirst().id()), store);
        var players = new ArrayList<ScriptedLobbyPlayer>();
        var clients = new ArrayList<LobbyClient>();
        for (int i = 0; i < people.size(); i++) {
            players.add(new ScriptedLobbyPlayer(60 + i));
            clients.add(join(host, people.get(i), players.get(i)));
        }
        var ann = players.getFirst();
        ann.lobby.await(view -> view.entrants().size() == 6);
        clients.forEach(client -> client.ready(true));
        ann.lobby.await(view -> view.entrants().stream().allMatch(EntrantView::ready));
        clients.getFirst().start();
        ann.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
        int before = 0;
        for (int i = 0; i < people.size(); i++) {
            var decks = DECKS.get(i).stream().<DeckChoice>map(id -> RunCards.starting(SETUP, id)).toList();
            var lineup = assertInstanceOf(Legal.class, RunCards.check().check(SETUP, decks)).lineup();
            var collection = RunCards.SUPPORT.person(lineup);
            before += collection.unbound().size();
            var pot = RunCards.SUPPORT.stakeChoices().cheapest(Band.I, collection.unbound());
            assertTrue(pot.isPresent(), people.get(i).name() + " pays into the Pot");
            assertEquals(List.of(), await(clients.get(i).submit(decks, pot)));
        }
        var roster = Roster.standard();
        for (var id : List.of("raymond-maarloeve", "josta")) {
            before += RunCards.SUPPORT.collection(roster.find(id).orElseThrow()).unbound().size();
        }
        // Dan is gone once the Cup starts, and does not show up for his Matches
        clients.getLast().close();

        // his first Series is lost by two forfeits; then Ann pauses, and the run is saved on the host
        ann.lobby.await(view -> view.phase() == LobbyPhase.PLAYING);
        ScriptedLobbyPlayer.await(() -> !ann.cups.isEmpty() && danPlayed(ann.cups.getLast()), "Dan's first Series");
        clients.getFirst().pause();
        ScriptedLobbyPlayer.await(() -> !ann.pauses.isEmpty(), "the pause");
        var name = ann.pauses.getFirst().orElseThrow();
        await(host.closed());
        assertEquals(List.of(name), store.names());

        // the next day Load reopens the lobby; the people, Dan too, rejoin with their identities
        var loaded = start(LobbyServer.resume(store.load(name), Tables.engine(), DeckPool.standard(), RuleSet.STANDARD),
                store);
        players.set(3, new ScriptedLobbyPlayer(70));
        clients.clear();
        for (int i = 0; i < people.size(); i++) {
            clients.add(join(loaded, people.get(i), players.get(i)));
        }
        players.getFirst().lobby.await(view -> view.phase() == LobbyPhase.PAUSED
                && view.entrants().stream().allMatch(EntrantView::present));
        clients.forEach(client -> client.ready(true));
        // Ann's views of the first lobby, where everyone was ready too, do not count
        players.getFirst().lobby.await(view -> view.phase() == LobbyPhase.PAUSED
                && view.entrants().stream().allMatch(entrant -> entrant.present() && entrant.ready()));
        clients.getFirst().start();
        var result = finished(loaded.cup(), players);

        // every Series of the league was played, the Characters' headless
        var bracket = result.cup().bracket();
        assertEquals(15, bracket.played().size());
        assertEquals(List.of(), result.failures());
        assertTrue(bracket.played().stream().anyMatch(played -> played.fixture().betweenCharacters()));
        assertTrue(result.people().keySet().stream().noneMatch(fixture -> fixture.betweenCharacters()));
        assertEquals(14, result.people().size(), "every Series a person played, before the pause and after");
        // Dan lost his first Series by two forfeits
        var dan = new Entrant.Person(3);
        var first = result.people().entrySet().stream().filter(entry -> entry.getKey().round() == 0
                && entry.getKey().has(dan)).findFirst().orElseThrow();
        var danSide = first.getKey().a().equals(dan) ? Side.A : Side.B;
        assertEquals(2, first.getValue().forfeits().get(danSide));
        assertEquals(Optional.of(danSide.other()), first.getValue().winner());
        // each Series a person played moved its Stake, unless the two shared no band
        var holdings = result.holdings().orElseThrow();
        result.people().forEach((fixture, series) -> {
            if (series.escrow() instanceof Escrow.Held held) {
                var winner = series.winner().orElse(Side.A);
                var lost = winner == Side.A ? held.b() : held.a();
                for (int card : lost.cards()) {
                    assertTrue(holdings.ledger().contains(new Transfer(card, fixture.entrant(winner.other()).id(),
                            fixture.entrant(winner).id())), fixture + " moved " + card);
                }
            } else {
                assertEquals(new Escrow.Unstaked(Escrow.Why.NO_SHARED_BAND), series.escrow(), fixture.toString());
            }
        });
        // and raised its winner's allowance; the Cup's winner by a Cup more
        var allowances = SETUP.terms().allowances();
        var standings = bracket.standings();
        for (var entrant : standings) {
            int won = (int) bracket.played().stream().filter(played -> played.fixture().has(entrant)
                    && played.fixture().entrant(played.outcome().winner()).equals(entrant)).count();
            int start = entrant instanceof Entrant.Seated(var character)
                    ? allowances.start(character.tier(), allowances.person()) : allowances.person();
            assertEquals(allowances.grown(start, won, entrant.equals(standings.getFirst())),
                    holdings.of(entrant).allowance(), entrant.id());
        }
        // the winner picks first from the Pot, the runner-up and third place take the rest
        var order = PotPayout.order(bracket);
        var payout = result.payout();
        assertFalse(payout.isEmpty());
        var takers = payout.stream().map(Transfer::to).distinct().toList();
        assertTrue(takers.size() <= 3);
        assertEquals(takers.stream().sorted((x, y) -> order.indexOf(x) - order.indexOf(y)).toList(), takers,
                "they pick in the order they finished");
        assertTrue(takers.getFirst().equals(order.getFirst()) || takers.stream().noneMatch(order.getFirst()::equals),
                "the winner first, when they paid in");
        // no card was made or lost, and the table lists Score and Cup bonus for people and Characters alike
        assertEquals(before, holdings.entrants().values().stream()
                .mapToInt(holding -> holding.collection().unbound().size()).sum());
        assertEquals(6, result.table().size());
        assertEquals(Optional.of(Placing.WINNER), result.table().getFirst().placing());
        assertTrue(result.table().getFirst().bonus() > 0);
        assertTrue(result.table().stream().allMatch(row -> row.placing().isPresent()));
    }

    /// The Cup's result, or a failure that says where every person's Series stood when it did not come.
    private static CupResult finished(CompletableFuture<CupResult> cup, List<ScriptedLobbyPlayer> players)
            throws Exception {
        try {
            return await(cup);
        } catch (TimeoutException e) {
            var where = new StringBuilder("the Cup did not end:");
            for (var player : players) {
                where.append("\n  series ").append(player.series.isEmpty() ? "none" : player.series.getLast());
                where.append("\n  holding ").append(player.holdings.isEmpty() ? "none"
                        : player.holdings.getLast().decks().stream().filter(RunDeck::flagged).toList());
            }
            var last = players.getFirst().cups.isEmpty() ? null : players.getFirst().cups.getLast();
            where.append("\n  cup ").append(last == null ? "none" : last.series());
            throw new AssertionError(where.toString(), e);
        }
    }

    /// Whether `view` shows a Series of Dan's played.
    private static boolean danPlayed(CupView view) {
        int dan = view.entrants().stream().map(entrant -> entrant.name()).toList().indexOf("Dan");
        return view.series().stream().anyMatch(series -> series.status() == CupSeriesStatus.PLAYED
                && (series.a() == dan || series.b() == dan));
    }
}
