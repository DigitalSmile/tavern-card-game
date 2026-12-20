package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.cup.CupEntrant;
import io.github.digitalsmile.tavern.net.lobby.cup.CupResult;
import io.github.digitalsmile.tavern.net.lobby.cup.CupRow;
import io.github.digitalsmile.tavern.net.lobby.cup.CupSeries;
import io.github.digitalsmile.tavern.net.lobby.cup.CupSeriesStatus;
import io.github.digitalsmile.tavern.net.lobby.cup.CupView;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem;
import io.github.digitalsmile.tavern.net.lobby.run.RunSupport;
import io.github.digitalsmile.tavern.net.lobby.save.SavedGame;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesResult;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.CupState;
import io.github.digitalsmile.tavern.net.server.HostThread;
import io.github.digitalsmile.tavern.net.server.Peer;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Localized;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.dossier.MatchReader;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.tournament.bracket.Bracket;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.bracket.League;
import io.github.digitalsmile.tavern.tournament.bracket.Played;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.control.Cup;
import io.github.digitalsmile.tavern.tournament.control.TournamentController;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.cup.Field;
import io.github.digitalsmile.tavern.tournament.cup.FieldRule;
import io.github.digitalsmile.tavern.tournament.play.SeriesPlayer;
import io.github.digitalsmile.tavern.tournament.score.SeriesPoints;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Stake;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;

import java.time.Duration;
import java.time.InstantSource;
import java.util.ArrayList;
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
/// - **A `run`** (ADR 0231) holds everyone's cards on the host ([HostedRun]): the Characters' Lineups are rebuilt
///   from theirs as each Series begins, a person's Series opens with its Stakes ([SeriesStakes]) once their decks
///   are playable, its end moves the Stake and grows the winner's allowance, and the Cup's end pays the Pot out.
///
/// A pause ([#pause], ADR 0232) stops the Cup between Matches and gives it as a save keeps it; [#resume] takes a
/// saved Cup up.
///
/// Used on the lobby's thread only; the controller tells it from its workers through `thread`.
final class CupHost implements Game {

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
    private final Optional<HostedRun> run;
    private final List<SeriesHost> restored = new ArrayList<>();
    private final List<String> failures = new ArrayList<>();
    private final CompletableFuture<SavedGame.Cup> paused = new CompletableFuture<>();
    private List<Transfer> payout = List.of();
    private boolean abandoned;
    private boolean pausing;

    /// @param people     the lobby's people, by their places
    /// @param characters the Characters the host added
    /// @param seed       the Cup's seed, from which every Series' comes
    /// @param workers    where the Characters' Series are played
    /// @param support    what a `run` works with; empty under `open`
    /// @param carried    the Holdings of the previous Cup of the same `run`, when there was one
    /// @param changed    called on every change, so the lobby shows it
    CupHost(Engine engine, GameSetup setup, SeriesHost.Tables tables, HostThread thread, InstantSource time,
            List<Member> people, List<CharacterProfile> characters, Calibration calibration, long seed,
            CharacterPlay play, ExecutorService workers, Duration choiceTime, Optional<RunSupport> support,
            Optional<Holdings> carried, Runnable changed) {
        var seeded = seeded(people.stream().map(Member::rating).toList(), characters, calibration, setup.bracket());
        var cup = Cup.gathered(rules(setup, seeded.size()), seed, seeded);
        var hosted = setup.holdsCollections()
                ? Optional.of(new HostedRun(setup, support.orElseThrow(), play.lineups(), people, characters, carried))
                : Optional.<HostedRun>empty();
        this(engine, setup, tables, thread, time, people, play, workers, choiceTime, changed, cup, hosted);
    }

    private CupHost(Engine engine, GameSetup setup, SeriesHost.Tables tables, HostThread thread, InstantSource time,
                    List<Member> people, CharacterPlay play, ExecutorService workers, Duration choiceTime,
                    Runnable changed, Cup cup, Optional<HostedRun> run) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.setup = Objects.requireNonNull(setup, "setup");
        this.tables = Objects.requireNonNull(tables, "tables");
        this.thread = Objects.requireNonNull(thread, "thread");
        this.time = Objects.requireNonNull(time, "time");
        this.people = List.copyOf(people);
        this.play = Objects.requireNonNull(play, "play");
        this.choiceTime = Objects.requireNonNull(choiceTime, "choiceTime");
        this.changed = Objects.requireNonNull(changed, "changed");
        this.run = run;
        var player = new SeriesPlayer(engine, play.lineups(), play.choices(), play.agents(engine));
        var points = new SeriesPoints(new MatchReader(engine, engine.catalog()));
        controller = run.map(found -> new TournamentController(cup, found.opening(), found.modern(), player, points,
                workers)).orElseGet(() -> new TournamentController(cup, player, points, workers));
    }

    /// The Cup of a lobby loaded from `saved` (ADR 0232): its Bracket played again from its Series as recorded, a
    /// `run`'s cards and Pot as they stood, the Series people finished, and those they had under way, which take up
    /// where they stopped when it starts. Its people are the lobby's, by their places, with their Lineups as saved.
    static CupHost resume(Engine engine, GameSetup setup, SeriesHost.Tables tables, HostThread thread,
                          InstantSource time, List<Member> people, List<CharacterProfile> characters,
                          CharacterPlay play, ExecutorService workers, Duration choiceTime,
                          Optional<RunSupport> support, Runnable changed, SavedGame.Cup saved, DeckPool pool) {
        var seeded = saved.seeded().stream().map(id -> entrant(id, characters)).toList();
        var cup = Cup.gathered(rules(setup, seeded.size()), saved.seed(), seeded);
        for (var played : saved.played()) {
            cup = cup.record(fixture(cup.bracket().pending(), played.round(), played.slot()), played.outcome());
        }
        var hosted = setup.holdsCollections()
                ? Optional.of(new HostedRun(setup, support.orElseThrow(), play.lineups(), people, characters,
                        saved.holdings().orElseThrow(), saved.pot()))
                : Optional.<HostedRun>empty();
        var host = new CupHost(engine, setup, tables, thread, time, people, play, workers, choiceTime, changed, cup,
                hosted);
        host.restore(saved, pool);
        return host;
    }

    private static CupRules rules(GameSetup setup, int field) {
        return new CupRules(field, new FieldRule.Gathered(), setup.bracket(), setup.format());
    }

    /// The entrant a saved Cup names `id`: a person by their place, a Character of `characters`, or the bye.
    private static Entrant entrant(String id, List<CharacterProfile> characters) {
        if (id.equals(Entrant.BYE.id())) {
            return Entrant.BYE;
        }
        for (var character : characters) {
            if (character.id().equals(id)) {
                return new Entrant.Seated(character);
            }
        }
        return Entrant.Person.parse(id).<Entrant>map(person -> person)
                .orElseThrow(() -> new IllegalArgumentException("no entrant " + id + " in the saved Cup"));
    }

    private static Fixture fixture(List<Fixture> fixtures, int round, int slot) {
        return fixtures.stream().filter(found -> found.round() == round && found.slot() == slot).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no Series " + round + "/" + slot + " in the Cup"));
    }

    /// The Series people finished and those they had under way, from `saved`.
    private void restore(SavedGame.Cup saved, DeckPool pool) {
        var cup = controller.cup();
        for (var done : saved.ended()) {
            ended.put(fixture(cup.bracket().fixtures(), done.round(), done.slot()), done.result());
        }
        failures.addAll(saved.failures());
        var holdings = controller.holdings();
        for (var underway : saved.underway()) {
            var fixture = fixture(cup.peoplesPending(), underway.round(), underway.slot());
            var a = SavedGame.Deck.lineup(underway.a(), pool, engine.catalog());
            var b = SavedGame.Deck.lineup(underway.b(), pool, engine.catalog());
            var contenders = List.of(contender(fixture.a(), a), contender(fixture.b(), b));
            var stakes = underway.escrow().map(escrow -> SeriesStakes.settled(run.orElseThrow().modern().choices(),
                    escrow)).or(() -> run.filter(_ -> setup.terms().stakes().on()).map(found ->
                    SeriesStakes.open(found.modern(), holdings.orElseThrow(), fixture, new Pair<>(a, b))));
            var host = host(cup, fixture, contenders, stakes);
            host.restore(underway, a, b);
            restored.add(host);
        }
    }

    /// The field in seed order, byes last ([Field#gathered]): the people at `ratings`, by their places, and
    /// `characters` at their calibrated Elos, the strongest first, ties by that order.
    static List<Entrant> seeded(List<Integer> ratings, List<CharacterProfile> characters, Calibration calibration,
                                BracketKind bracket) {
        var entrants = new ArrayList<Entrant>();
        for (int place = 0; place < ratings.size(); place++) {
            entrants.add(new Entrant.Person(place));
        }
        characters.forEach(character -> entrants.add(new Entrant.Seated(character)));
        return Field.gathered(entrants, entrant -> switch (entrant) {
            case Entrant.Person(var place) -> ratings.get(place);
            case Entrant.Seated(var character) -> calibration.eloOf(character);
            case Entrant.Player(), Entrant.Bye() -> throw new IllegalArgumentException("not in a lobby: " + entrant);
        }, bracket);
    }

    /// Completes with the Cup once it is over.
    CompletableFuture<CupResult> result() {
        return result;
    }

    /// Starts the first round, or goes on from where a saved Cup stopped; in a `run` each person hears what they
    /// hold.
    void start() {
        controller.listen(() -> thread.post(this::advance));
        controller.start();
        run.ifPresent(hosted -> people.forEach(member -> hosted.show(controller, member)));
        restored.forEach(SeriesHost::start);
        advance();
    }

    /// The owner pauses the Cup (ADR 0232): no Series opens after this, the Characters' Series under way stop (they
    /// are played again from the Cup's seed when it goes on), and each Series a person plays stops at its next point
    /// between Matches. Completes with the Cup as it stands once every one has; fails when the Cup ends first.
    CompletableFuture<SavedGame.Cup> pause() {
        if (!pausing) {
            pausing = true;
            controller.stop();
            hosted.values().forEach(host -> host.pause(this::parked));
            parked();
        }
        return paused;
    }

    /// A Series stopped or ended while pausing: once none plays on, the Cup is saved.
    private void parked() {
        if (paused.isDone() || hosted.values().stream().anyMatch(host -> !host.parked())) {
            return;
        }
        var cup = controller.cup();
        if (cup.over()) {
            paused.completeExceptionally(new IllegalStateException("the Cup ended before it paused"));
            return;
        }
        paused.complete(new SavedGame.Cup(cup.seed(), cup.bracket().seeded().stream().map(Entrant::id).toList(),
                cup.bracket().played().stream().map(done -> new SavedGame.Played(done.fixture().round(),
                        done.fixture().slot(), done.outcome())).toList(),
                controller.holdings(), run.map(HostedRun::paid).orElse(List.of()),
                ended.entrySet().stream().map(entry -> new SavedGame.Ended(entry.getKey().round(),
                        entry.getKey().slot(), entry.getValue())).toList(),
                hosted.entrySet().stream().map(entry -> entry.getValue().saved(entry.getKey().round(),
                        entry.getKey().slot())).toList(),
                failures()));
    }

    /// The Characters' Series that broke, before a pause and after it.
    private List<String> failures() {
        var all = new ArrayList<>(failures);
        all.addAll(controller.failures());
        return all;
    }

    // ---------------------------------------------------------------- the people

    @Override
    public void stake(Member member, Optional<Stake> stake) {
        seriesOf(member).ifPresentOrElse(host -> host.stake(member, stake), () -> answer(member));
    }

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
        run.ifPresent(hosted -> hosted.show(controller, member));
        seriesOf(member).ifPresent(host -> host.connected(member));
    }

    /// `member` repairs the deck `id` of their Lineup with `list` between their Series of a `run`; the problems
    /// that keep it out, none when it is theirs now and a Series that waited on it opens.
    List<LineupProblem> repair(Member member, String id, DeckList list) {
        if (run.isEmpty() || seriesOf(member).isPresent() || result.isDone()) {
            return List.of(new LineupProblem.NotNow());
        }
        var problems = run.get().repair(controller.holdings().orElseThrow(), member, id, list);
        if (problems.isEmpty()) {
            run.get().show(controller, member);
            advance();
        }
        return problems;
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
            if (!pausing && !hosted.containsKey(fixture) && ready(fixture)) {
                open(cup, fixture);
            }
        }
        if (cup.over()) {
            run.ifPresent(found -> payout = found.finish(controller, cup.bracket()));
            result.complete(new CupResult(cup, ended, controller.watched(), table(cup), failures(),
                    controller.holdings(), payout));
        }
        changed.run();
    }

    /// Whether `fixture`'s people may play it now: in a `run`, none of their decks is flagged.
    private boolean ready(Fixture fixture) {
        return run.map(found -> found.ready(controller.holdings().orElseThrow(), fixture)).orElse(true);
    }

    private void open(Cup cup, Fixture fixture) {
        var holdings = controller.holdings();
        var contenders = List.of(contender(fixture.a(), holdings), contender(fixture.b(), holdings));
        var stakes = run.filter(_ -> setup.terms().stakes().on()).map(found -> SeriesStakes.open(found.modern(),
                holdings.orElseThrow(), fixture, Pair.of(side -> contenders.get(side.ordinal()).lineup())));
        host(cup, fixture, contenders, stakes).start();
    }

    /// `fixture`'s Series between `contenders`, hosted but not started.
    private SeriesHost host(Cup cup, Fixture fixture, List<Contender> contenders, Optional<SeriesStakes> stakes) {
        var host = new SeriesHost(engine, setup, tables, thread, time, contenders, play, stakes,
                cup.seriesSeed(fixture), choiceTime, changed);
        hosted.put(fixture, host);
        host.result().whenComplete((done, error) -> thread.post(() -> seriesEnded(fixture, done, error)));
        return host;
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
        controller.record(fixture, outcome(done), done.escrow());
        run.ifPresent(found -> found.afterSeries(controller, fixture));
        hosted.remove(fixture);
        if (pausing) {
            parked();
        }
    }

    /// How a Series ended, as the Bracket counts it: abandoned by both, it goes to the higher seed.
    static SeriesOutcome outcome(SeriesResult done) {
        return new SeriesOutcome(done.winner().orElse(Side.A), done.wins(Side.A), done.wins(Side.B),
                done.points().a(), done.points().b());
    }

    /// `entrant` as a side of a Series taken up after a pause, on `lineup` as it began.
    private Contender contender(Entrant entrant, Lineup lineup) {
        return switch (entrant) {
            case Entrant.Person(var place) -> new Contender.Person(people.get(place));
            case Entrant.Seated(var character) -> new Contender.Character(character, lineup);
            case Entrant.Player(), Entrant.Bye() -> throw new IllegalArgumentException("not a contender: " + entrant);
        };
    }

    /// `entrant` as a side of a Series beginning while everyone holds `holdings`: in a `run` a Character's Lineup
    /// is rebuilt from its cards.
    private Contender contender(Entrant entrant, Optional<Holdings> holdings) {
        int size = setup.format().lineup();
        return switch (entrant) {
            case Entrant.Person(var place) -> new Contender.Person(people.get(place));
            case Entrant.Seated(var character) -> new Contender.Character(character, run.isPresent()
                    ? run.get().lineup(holdings.orElseThrow(), character, size) : play.lineups().of(character, size));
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
        var pot = run.filter(_ -> setup.terms().stakes().on()).map(found -> found.pot(field::indexOf));
        return new CupView(setup.bracket(), setup.format(), entrants, series, table(cup), index, cup.over(), pot);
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
            return new CupSeries(fixture.round(), fixture.slot(), a, b, CupSeriesStatus.BYE,
                    Optional.of(new SeriesOutcome(Side.A, 0, 0, 0, 0)));
        }
        var played = bracket.played().stream().filter(done -> done.fixture().equals(fixture)).map(Played::outcome)
                .findFirst();
        if (played.isPresent()) {
            return new CupSeries(fixture.round(), fixture.slot(), a, b, CupSeriesStatus.PLAYED, played);
        }
        CupSeriesStatus status;
        if (!bracket.pending().contains(fixture)) {
            status = CupSeriesStatus.WAITING;
        } else if (fixture.betweenCharacters()) {
            status = CupSeriesStatus.HEADLESS;
        } else if (hosted.containsKey(fixture)) {
            status = CupSeriesStatus.PLAYING;
        } else {
            status = ready(fixture) ? CupSeriesStatus.WAITING : CupSeriesStatus.REPAIRING;
        }
        return new CupSeries(fixture.round(), fixture.slot(), a, b, status, Optional.empty());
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
