package io.github.digitalsmile.gwent.net.lobby.server;

import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.cup.CupEntrant;
import io.github.digitalsmile.gwent.net.lobby.cup.CupResult;
import io.github.digitalsmile.gwent.net.lobby.cup.CupRow;
import io.github.digitalsmile.gwent.net.lobby.cup.CupSeries;
import io.github.digitalsmile.gwent.net.lobby.cup.CupSeriesStatus;
import io.github.digitalsmile.gwent.net.lobby.cup.CupView;
import io.github.digitalsmile.gwent.net.lobby.series.SeriesResult;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.CupState;
import io.github.digitalsmile.gwent.net.server.HostThread;
import io.github.digitalsmile.gwent.net.server.Peer;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Localized;
import io.github.digitalsmile.gwent.roster.dossier.MatchReader;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.tournament.bracket.Bracket;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.bracket.League;
import io.github.digitalsmile.gwent.tournament.bracket.Played;
import io.github.digitalsmile.gwent.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.gwent.tournament.control.Cup;
import io.github.digitalsmile.gwent.tournament.control.TournamentController;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.cup.FieldRule;
import io.github.digitalsmile.gwent.tournament.play.SeriesPlayer;
import io.github.digitalsmile.gwent.tournament.score.SeriesPoints;
import io.github.digitalsmile.gwent.tournament.series.Side;

import java.time.Duration;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/// A multiplayer Cup on a lobby (game-flow 7.5, ADR 0202): its people and the Characters the host added, on the
/// Tournament Controller that plays single-player Cups.
///
/// - **The field** is seeded by Elo, the strongest first: a person's multiplayer rating, a Character's calibrated
///   Elo; ties go by the lobby's order, people before Characters. A knockout is played on the smallest Bracket of
///   4, 8 or 16 that holds everyone, the empty slots byes for the top seeds; a league of an odd field rests one
///   entrant a round.
/// - **A round's Series run at once.** Each with a person is a [SeriesHost] on its own match tables over the
///   lobby's connections; one between two Characters is played headless on the workers, as in a single-player
///   Cup. The Cup moves on when every Series of the round is over.
/// - **A Series' outcome** is its winner (the higher seed's when both forfeited twice), the Matches each won and
///   the Score each earned.
/// - **Spectators** watch a Series a person plays ([#watch]); an eliminated person watches from a spectator's
///   connection. The Characters' Series are kept as replays ([CupResult#characters]).
///
/// Used on the lobby's thread only; the controller tells it from its workers through `thread`.
final class CupHost implements Game {

    /// The knockouts' sizes.
    private static final List<Integer> KNOCKOUTS = List.of(4, 8, 16);

    private final Engine engine;
    private final GameSetup setup;
    private final SeriesHost.Tables tables;
    private final HostThread thread;
    private final InstantSource time;
    private final List<Member> people;
    private final CharacterPlay play;
    private final Duration choiceTime;
    private final Runnable changed;
    private final TournamentController controller;
    private final Map<Fixture, SeriesHost> hosted = new LinkedHashMap<>();
    private final Map<Fixture, SeriesResult> ended = new LinkedHashMap<>();
    private final CompletableFuture<CupResult> result = new CompletableFuture<>();
    private boolean abandoned;

    /// @param people     the lobby's people, by their places
    /// @param characters the Characters the host added
    /// @param seed       the Cup's seed, from which every Series' comes
    /// @param workers    where the Characters' Series are played
    /// @param changed    called on every change, so the lobby shows it
    CupHost(Engine engine, GameSetup setup, SeriesHost.Tables tables, HostThread thread, InstantSource time,
            List<Member> people, List<CharacterProfile> characters, Calibration calibration, long seed,
            CharacterPlay play, ExecutorService workers, Duration choiceTime, Runnable changed) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.setup = Objects.requireNonNull(setup, "setup");
        this.tables = Objects.requireNonNull(tables, "tables");
        this.thread = Objects.requireNonNull(thread, "thread");
        this.time = Objects.requireNonNull(time, "time");
        this.people = List.copyOf(people);
        this.play = Objects.requireNonNull(play, "play");
        this.choiceTime = Objects.requireNonNull(choiceTime, "choiceTime");
        this.changed = Objects.requireNonNull(changed, "changed");
        var seeded = seeded(this.people.stream().map(Member::rating).toList(), characters, calibration,
                setup.bracket());
        var rules = new CupRules(seeded.size(), new FieldRule.Gathered(), setup.bracket(), setup.format());
        var player = new SeriesPlayer(engine, play.lineups(), play.choices(), play.effort(), play.clock());
        controller = new TournamentController(Cup.gathered(rules, seed, seeded), player,
                new SeriesPoints(new MatchReader(engine, engine.catalog())), workers);
    }

    /// The field in seed order, byes last: the people at `ratings`, by their places, and `characters` at their
    /// calibrated Elos, the strongest first, ties by that order; a knockout filled to 4, 8 or 16, an odd league
    /// to even.
    static List<Entrant> seeded(List<Integer> ratings, List<CharacterProfile> characters, Calibration calibration,
                                BracketKind bracket) {
        record Seed(Entrant entrant, int elo) {
        }
        var seeds = new ArrayList<Seed>();
        for (int place = 0; place < ratings.size(); place++) {
            seeds.add(new Seed(new Entrant.Person(place), ratings.get(place)));
        }
        for (var character : characters) {
            seeds.add(new Seed(new Entrant.Seated(character), calibration.eloOf(character)));
        }
        seeds.sort(Comparator.comparingInt(Seed::elo).reversed());
        var seeded = new ArrayList<Entrant>(seeds.stream().map(Seed::entrant).toList());
        int count = seeded.size();
        int size = switch (bracket) {
            case KNOCKOUT -> KNOCKOUTS.stream().filter(slots -> slots >= count).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("a knockout of " + count));
            case LEAGUE -> count + count % 2;
        };
        while (seeded.size() < size) {
            seeded.add(Entrant.BYE);
        }
        return List.copyOf(seeded);
    }

    /// Completes with the Cup once it is over.
    CompletableFuture<CupResult> result() {
        return result;
    }

    /// Starts the first round.
    void start() {
        controller.listen(() -> thread.post(this::advance));
        controller.start();
        advance();
    }

    // ---------------------------------------------------------------- the people

    @Override
    public void ban(Member member, String deck) {
        seriesOf(member).ifPresentOrElse(host -> host.ban(member, deck), () -> answer(member));
    }

    @Override
    public void pick(Member member, String deck) {
        seriesOf(member).ifPresentOrElse(host -> host.pick(member, deck), () -> answer(member));
    }

    /// A choice out of turn is answered with the Cup.
    private void answer(Member member) {
        member.send(new CupState(view(Optional.of(member))));
    }

    @Override
    public void connected(Member member) {
        seriesOf(member).ifPresent(host -> host.connected(member));
    }

    @Override
    public void left(Peer peer) {
        hosted.values().forEach(host -> host.left(peer));
    }

    @Override
    public boolean seats(Peer peer) {
        return hosted.values().stream().anyMatch(host -> host.seats(peer));
    }

    @Override
    public void act(Peer peer, int sequence, Action action) {
        hosted.values().stream().filter(host -> host.seats(peer)).findFirst()
                .ifPresent(host -> host.act(peer, sequence, action));
    }

    @Override
    public void concede(Peer peer) {
        hosted.values().stream().filter(host -> host.seats(peer)).findFirst().ifPresent(host -> host.concede(peer));
    }

    /// `peer` watches the Series `index` of the Cup's view; false when it is not one a person plays now.
    boolean watch(Peer peer, int index) {
        var fixtures = controller.cup().bracket().fixtures();
        if (index < 0 || index >= fixtures.size() || !hosted.containsKey(fixtures.get(index))) {
            return false;
        }
        hosted.get(fixtures.get(index)).watch(peer);
        return true;
    }

    @Override
    public void abandon(Throwable why) {
        abandoned = true;
        controller.stop();
        hosted.values().forEach(host -> host.abandon(why));
        result.completeExceptionally(why);
    }

    private Optional<SeriesHost> seriesOf(Member member) {
        return hosted.values().stream().filter(host -> host.has(member) && !host.over()).findFirst();
    }

    // ---------------------------------------------------------------- the rounds

    /// Opens every pending Series a person plays that is not open yet; finishes the Cup once it is over.
    private void advance() {
        if (abandoned || result.isDone()) {
            return;
        }
        var cup = controller.cup();
        for (var fixture : cup.peoplesPending()) {
            if (!hosted.containsKey(fixture)) {
                open(cup, fixture);
            }
        }
        if (cup.over()) {
            result.complete(new CupResult(cup, ended, controller.watched(), table(cup), controller.failures()));
        }
        changed.run();
    }

    private void open(Cup cup, Fixture fixture) {
        var host = new SeriesHost(engine, setup, tables, thread, time, List.of(contender(fixture.a()),
                contender(fixture.b())), play, cup.seriesSeed(fixture), choiceTime, changed);
        hosted.put(fixture, host);
        host.result().whenComplete((done, error) -> thread.post(() -> seriesEnded(fixture, done, error)));
        host.start();
    }

    private void seriesEnded(Fixture fixture, SeriesResult done, Throwable error) {
        if (abandoned) {
            return;
        }
        if (error != null) {
            abandon(error);
            return;
        }
        ended.put(fixture, done);
        controller.record(fixture, outcome(done));
        hosted.remove(fixture);
    }

    /// How a Series ended, as the Bracket counts it: abandoned by both, it goes to the higher seed.
    static SeriesOutcome outcome(SeriesResult done) {
        var winner = done.winner().map(side -> Side.values()[side]).orElse(Side.A);
        return new SeriesOutcome(winner, done.wins(0), done.wins(1), done.points().get(0), done.points().get(1));
    }

    private Contender contender(Entrant entrant) {
        return switch (entrant) {
            case Entrant.Person(var place) -> new Contender.Person(people.get(place));
            case Entrant.Seated(var character) -> new Contender.Character(character,
                    play.lineups().of(character, setup.format().lineup()));
            case Entrant.Player(), Entrant.Bye() -> throw new IllegalArgumentException("not a contender: " + entrant);
        };
    }

    // ---------------------------------------------------------------- views

    /// The Cup as `you` sees it: a person, or a spectator.
    CupView view(Optional<Member> you) {
        var cup = controller.cup();
        var bracket = cup.bracket();
        var field = field(bracket);
        var entrants = field.stream().map(entrant -> new CupEntrant(name(entrant), switch (entrant) {
            case Entrant.Seated(var character) -> Optional.of(character.id());
            default -> Optional.<String>empty();
        }, out(bracket, entrant))).toList();
        var series = bracket.fixtures().stream().map(fixture -> series(bracket, field, fixture)).toList();
        int index = you.map(member -> field.indexOf(new Entrant.Person(people.indexOf(member)))).orElse(-1);
        return new CupView(setup.bracket(), setup.format(), entrants, series, table(cup), index, cup.over());
    }

    private static List<Entrant> field(Bracket bracket) {
        return bracket.seeded().stream().filter(entrant -> !(entrant instanceof Entrant.Bye)).toList();
    }

    private String name(Entrant entrant) {
        return switch (entrant) {
            case Entrant.Person(var place) -> people.get(place).name();
            case Entrant.Seated(var character) -> character.name().in(Localized.ENGLISH);
            case Entrant.Player(), Entrant.Bye() -> entrant.id();
        };
    }

    /// Whether a knockout put `entrant` out.
    private static boolean out(Bracket bracket, Entrant entrant) {
        return !(bracket instanceof League) && bracket.played().stream().anyMatch(played ->
                played.fixture().has(entrant) && !played.fixture().entrant(played.outcome().winner()).equals(entrant));
    }

    private CupSeries series(Bracket bracket, List<Entrant> field, Fixture fixture) {
        int a = field.indexOf(fixture.a());
        int b = fixture.bye() ? -1 : field.indexOf(fixture.b());
        if (fixture.bye()) {
            return new CupSeries(fixture.round(), fixture.slot(), a, b, CupSeriesStatus.BYE, Optional.of(0), 0, 0, 0,
                    0);
        }
        var played = bracket.played().stream().filter(done -> done.fixture().equals(fixture)).map(Played::outcome)
                .findFirst();
        if (played.isPresent()) {
            var outcome = played.get();
            return new CupSeries(fixture.round(), fixture.slot(), a, b, CupSeriesStatus.PLAYED,
                    Optional.of(outcome.winner().ordinal()), outcome.winsA(), outcome.winsB(), outcome.pointsA(),
                    outcome.pointsB());
        }
        var status = fixture.betweenCharacters() ? CupSeriesStatus.HEADLESS : CupSeriesStatus.PLAYING;
        return new CupSeries(fixture.round(), fixture.slot(), a, b, status, Optional.empty(), 0, 0, 0, 0);
    }

    /// The table: a league's order, a knockout's standings once over and its seeds before; with placings and
    /// bonuses once over.
    private static List<CupRow> table(Cup cup) {
        var bracket = cup.bracket();
        var field = field(bracket);
        List<Entrant> order = switch (bracket) {
            case League league -> league.table().stream().map(League.Row::entrant).toList();
            default -> cup.over() ? bracket.standings() : field;
        };
        return order.stream().map(entrant -> {
            int series = 0;
            int difference = 0;
            int points = 0;
            for (var done : bracket.played()) {
                if (!done.fixture().has(entrant)) {
                    continue;
                }
                var side = done.fixture().a().equals(entrant) ? Side.A : Side.B;
                series += done.outcome().winner() == side ? 1 : 0;
                difference += done.outcome().wins(side) - done.outcome().wins(side.other());
                points += done.outcome().points(side);
            }
            return new CupRow(field.indexOf(entrant), series, difference, points,
                    cup.over() ? Optional.of(bracket.placing(entrant)) : Optional.empty(),
                    cup.over() ? cup.bonus(entrant) : 0);
        }).toList();
    }
}
