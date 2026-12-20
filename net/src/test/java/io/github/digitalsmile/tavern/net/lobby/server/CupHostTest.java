package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.host.fixture.Eventually;
import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.net.fixture.ScriptedLobbyPlayer;
import io.github.digitalsmile.tavern.net.fixture.SeenLobbies;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.CharacterPick;
import io.github.digitalsmile.tavern.net.lobby.EntrantView;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.client.LobbyClient;
import io.github.digitalsmile.tavern.net.lobby.cup.CupSeriesStatus;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Predefined;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesResult;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.bracket.Placing;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Multiplayer Cups on a lobby (game-flow 7.5, ADR 0202): people and Characters, rounds in parallel, byes, the
/// table, and an eliminated person watching.
@Tag("data")
class CupHostTest {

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

    /// A lobby whose Characters play at a fiftieth of their Budgets: the Cup's rules are checked, not their strength.
    private LobbyServer lobby(GameSetup setup) throws IOException {
        var server = LobbyServer.builder(setup, Tables.engine(), DeckPool.standard(), RuleSet.STANDARD, ann.id())
                .cards(Tables.FINGERPRINT).seed(23).verifyViews(true).characters(0.02, null).start();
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

    /// Ann and Bob in, ready, started, one Predefined deck each.
    private void gather(LobbyClient a, ScriptedLobbyPlayer annPlays, LobbyClient b, int entrants) throws Exception {
        annPlays.lobby.await(view -> view.entrants().size() == entrants);
        a.ready(true);
        b.ready(true);
        annPlays.lobby.await(view -> view.entrants().stream().allMatch(EntrantView::ready));
        a.start();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
        assertEquals(List.of(), await(a.submit(List.of(new Predefined("nr-siege")))));
        assertEquals(List.of(), await(b.submit(List.of(new Predefined("ng-knights")))));
    }

    @Test
    void aLeagueOfThreeRestsEachEntrantOnceAndListsEveryonesScoreAndBonus() throws Exception {
        // given: Ann, Bob and Josta in a league of three, best of one
        var setup = GameSetup.cup(Mode.CLASSIC, BracketKind.LEAGUE, 3, SeriesFormat.BO1)
                .withCharacters(List.of(new CharacterPick.Named("josta")));
        var server = lobby(setup);
        var annPlays = new ScriptedLobbyPlayer(1);
        var bobPlays = new ScriptedLobbyPlayer(2);
        var a = join(server, ann, 1000, annPlays);
        var b = join(server, bob, 1100, bobPlays);
        // the lobby lists the Character as an entrant, present and ready with its Lineup
        var listed = annPlays.lobby.await(view -> view.entrants().size() == 3);
        var josta = listed.entrants().get(2);
        assertEquals(Optional.of("josta"), josta.character());
        assertTrue(josta.present() && josta.ready() && josta.lineup());
        gather(a, annPlays, b, 3);
        // the first round plays; the later rounds wait (ADR 0232)
        ScriptedLobbyPlayer.await(() -> !annPlays.cups.isEmpty(), "the Cup");
        var opening = annPlays.cups.getFirst();
        assertTrue(opening.series().stream().filter(series -> series.round() > 0
                && series.status() != CupSeriesStatus.BYE).allMatch(series -> series.status() == CupSeriesStatus.WAITING
                || series.status() == CupSeriesStatus.PLAYED), opening.series().toString());
        // when: the Cup is played
        var result = await(server.cup());
        // then: three Series in three rounds, each with a person, the bye resting one entrant a round
        assertEquals(3, result.cup().bracket().played().size());
        assertEquals(3, result.people().size());
        assertEquals(List.of(), List.copyOf(result.characters().keySet()));
        assertEquals(3, result.cup().bracket().fixtures().stream().filter(fixture -> fixture.bye()).count());
        // and the table lists Score and Cup bonus for people and Characters alike
        assertEquals(3, result.table().size());
        assertEquals(Optional.of(Placing.WINNER), result.table().getFirst().placing());
        assertTrue(result.table().getFirst().bonus() > 0);
        assertEquals(result.table().stream().mapToInt(row -> row.points()).sum(),
                result.people().values().stream().mapToInt(series -> series.points().a() + series.points().b())
                        .sum(), "every Series' Score in the table");
        // against Josta a person plays for her Tier, the multiplayer rating kept
        var tier = Roster.standard().find("josta").orElseThrow().tier();
        ScriptedLobbyPlayer.await(() -> annPlays.scores.size() == 2, "Ann's two Scores");
        var vsJosta = annPlays.scores.stream().filter(score -> score.factorPercent()
                == Math.round(100 * tier.scoreFactor()) && score.ratingBefore() == score.ratingAfter()).count();
        assertTrue(vsJosta >= 1, "a Score against Josta: " + annPlays.scores);
        // and both clients see the Cup over
        ScriptedLobbyPlayer.await(() -> !bobPlays.cups.isEmpty() && bobPlays.cups.getLast().over(), "Bob sees it over");
        var last = bobPlays.cups.getLast();
        assertEquals("Bob", last.entrants().get(last.you()).name());
        assertTrue(last.series().stream().allMatch(series -> series.status() == CupSeriesStatus.PLAYED
                || series.status() == CupSeriesStatus.BYE));
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.OVER);
    }

    @Test
    void aKnockoutOfFivePlaysTheCharactersHeadlessAndTheLoserWatchesTheNextRound() throws Exception {
        // given: Ann, Bob and three Characters in a knockout of eight: three byes for the top seeds
        var setup = GameSetup.cup(Mode.CLASSIC, BracketKind.KNOCKOUT, 8, SeriesFormat.BO1)
                .withCharacters(List.of(new CharacterPick.Named("josta"), new CharacterPick.Named("raymond-maarloeve"),
                        new CharacterPick.Named("zyvik")));
        var server = lobby(setup);
        var annPlays = new ScriptedLobbyPlayer(5);
        var bobPlays = new ScriptedLobbyPlayer(6);
        // whoever reaches the semi-final holds it until the watcher is in
        annPlays.holdIn(1);
        bobPlays.holdIn(1);
        var a = join(server, ann, 900, annPlays);
        var b = join(server, bob, 1000, bobPlays);
        // the people are seeded lowest: they meet in the first round
        gather(a, annPlays, b, 5);
        ScriptedLobbyPlayer.await(() -> annPlays.cups.size() > 0, "the Cup");
        var first = annPlays.cups.getFirst();
        assertEquals(5, first.entrants().size());
        var opening = first.series().stream().filter(series -> series.status() == CupSeriesStatus.PLAYING).toList();
        assertEquals(1, opening.size(), "the people's Series; the Characters went through their byes");
        assertEquals(3, first.series().stream().filter(series -> series.status() == CupSeriesStatus.BYE).count());
        // when: the loser of the first round watches the semi-final the winner plays
        ScriptedLobbyPlayer.await(() -> annPlays.cups.getLast().series().size() > 4, "the semi-finals");
        var semis = annPlays.cups.getLast();
        var peoples = semis.series().stream().filter(series -> series.round() == 0
                && series.status() == CupSeriesStatus.PLAYED).findFirst().orElseThrow();
        int loser = peoples.outcome().orElseThrow().winner() == Side.A ? peoples.b() : peoples.a();
        var who = semis.entrants().get(loser).name().equals("Ann") ? ann : bob;
        var winner = who == ann ? bobPlays : annPlays;
        var watched = new CopyOnWriteArrayList<View>();
        var watcher = LobbyClient.watch(Tables.joining(server.address(), who), new SeenLobbies()::accept,
                (PlayerOccupant) watched::add);
        open.add(watcher);
        await(watcher.entered());
        int index = -1;
        for (int i = 0; i < semis.series().size(); i++) {
            if (semis.series().get(i).status() == CupSeriesStatus.PLAYING) {
                index = i;
            }
        }
        assertTrue(index >= 0, "a semi-final with a person: " + semis.series());
        ScriptedLobbyPlayer.await(winner::holding, "the semi-final held");
        watcher.watchSeries(index);
        ScriptedLobbyPlayer.await(() -> !watched.isEmpty(), "the watcher in");
        winner.release();
        var result = await(server.cup());
        // then: four Series were played, the Characters' headless (the final too when the person lost the
        // semi-final), and the watcher saw public Views only
        assertEquals(4, result.cup().bracket().played().size());
        assertEquals(4, result.characters().size() + result.people().size());
        assertTrue(result.characters().size() >= 1);
        assertTrue(result.characters().keySet().stream().allMatch(fixture -> fixture.betweenCharacters()));
        assertEquals(List.of(), result.failures());
        assertTrue(result.people().keySet().stream().noneMatch(fixture -> fixture.betweenCharacters()));
        assertTrue(result.cup().bracket().played().stream().allMatch(played -> !played.fixture().bye()));
        assertTrue(watched.size() > 1, "the watcher saw the semi-final played");
        assertTrue(watched.stream().allMatch(view -> view.viewer() == Viewer.SPECTATOR));
        ScriptedLobbyPlayer.await(() -> annPlays.cups.getLast().over(), "Ann sees it over");
        var over = annPlays.cups.getLast();
        assertTrue(over.entrants().get(loser).out());
        assertEquals(5, over.table().size());
    }

    @Test
    void aCupStartsWithThreeEntrantsAndTakesNoMorePeopleThanItsPlaces() throws Exception {
        // given: a knockout of four with three Characters: one place for a person
        var setup = GameSetup.cup(Mode.CLASSIC, BracketKind.KNOCKOUT, 4, SeriesFormat.BO1)
                .withCharacters(List.of(new CharacterPick.Named("josta"), new CharacterPick.OfTier(StrengthTier.T1),
                        new CharacterPick.OfTier(StrengthTier.T1)));
        var server = lobby(setup);
        var annSees = new SeenLobbies();
        var a = LobbyClient.join(Tables.joining(server.address(), ann), annSees);
        open.add(a);
        await(a.entered());
        var b = LobbyClient.join(Tables.joining(server.address(), bob), new SeenLobbies());
        open.add(b);
        assertThrows(Exception.class, () -> await(b.entered()), "the lobby is full");
        var listed = annSees.await(view -> view.entrants().size() == 4);
        assertEquals(2, listed.entrants().stream().filter(entrant -> entrant.character().isPresent()
                && !entrant.character().get().equals("josta")).count(), "two of T1 drawn");
        // and a league of three with one Character does not start with one person
        var league = lobby(GameSetup.cup(Mode.CLASSIC, BracketKind.LEAGUE, 3, SeriesFormat.BO1)
                .withCharacters(List.of(new CharacterPick.Named("josta"))));
        var alone = new SeenLobbies();
        var c = LobbyClient.join(Tables.joining(league.address(), ann), alone);
        open.add(c);
        await(c.entered());
        c.ready(true);
        alone.await(view -> view.entrants().getFirst().ready());
        int before = alone.seen.size();
        c.start();
        // the lobby answers a start it refuses with the lobby as it stands
        Eventually.until(() -> alone.seen.size() > before, "the lobby's answer to the start");
        assertEquals(LobbyPhase.GATHERING, alone.seen.getLast().phase());
    }

    @Test
    void theCharactersAreResolvedFromTheRoster() {
        var roster = Roster.standard();
        var drawn = LobbyServer.characters(List.of(new CharacterPick.OfTier(StrengthTier.T2),
                new CharacterPick.Named("josta")), roster, new SplittableRandom(1));
        assertEquals("josta", drawn.getFirst().id(), "the named first");
        assertEquals(StrengthTier.T2, drawn.get(1).tier());
        assertEquals(drawn, LobbyServer.characters(List.of(new CharacterPick.OfTier(StrengthTier.T2),
                new CharacterPick.Named("josta")), roster, new SplittableRandom(1)), "the same seed, the same draw");
        assertThrows(IllegalArgumentException.class, () -> LobbyServer.characters(
                List.of(new CharacterPick.Named("nobody")), roster, new SplittableRandom(1)));
        assertThrows(IllegalArgumentException.class, () -> LobbyServer.characters(
                List.of(new CharacterPick.Named("josta"), new CharacterPick.Named("josta")), roster,
                new SplittableRandom(1)));
    }

    @Test
    void theFieldIsSeededByEloAndFilledWithByes() {
        var calibration = Calibration.standard();
        var josta = Roster.standard().find("josta").orElseThrow();
        int elo = calibration.eloOf(josta);
        // a knockout of three people and Josta, a person rated as she is: people before Characters on a tie
        var seeded = CupHost.seeded(List.of(elo - 100, elo, elo + 100), List.of(josta), calibration,
                BracketKind.KNOCKOUT);
        assertEquals(List.of(new Entrant.Person(2), new Entrant.Person(1), new Entrant.Seated(josta),
                new Entrant.Person(0)), seeded);
        // five in a knockout fill eight; five in a league rest one a round
        var five = List.of(1000, 1100, 1200, 1300);
        assertEquals(3, CupHost.seeded(five, List.of(josta), calibration, BracketKind.KNOCKOUT).stream()
                .filter(entrant -> entrant instanceof Entrant.Bye).count());
        assertEquals(Entrant.BYE, CupHost.seeded(five, List.of(josta), calibration, BracketKind.LEAGUE).getLast());
    }

    @Test
    void anAbandonedSeriesGoesToTheHigherSeed() {
        var abandoned = new SeriesResult(Optional.empty(), List.of(), List.of(), new Pair<>(2, 2), new Pair<>(0, 40),
                new Escrow.Unstaked(Escrow.Why.STAKES_OFF));
        var outcome = CupHost.outcome(abandoned);
        assertEquals(Side.A, outcome.winner());
        assertEquals(40, outcome.pointsB());
    }
}
