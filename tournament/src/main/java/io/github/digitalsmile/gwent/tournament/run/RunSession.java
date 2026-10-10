package io.github.digitalsmile.gwent.tournament.run;

import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.record.Booking;
import io.github.digitalsmile.gwent.profile.record.Booking.Booked;
import io.github.digitalsmile.gwent.profile.record.Difficulty;
import io.github.digitalsmile.gwent.profile.record.MatchReport;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.record.Record;
import io.github.digitalsmile.gwent.profile.record.Result;
import io.github.digitalsmile.gwent.profile.record.RunMatch;
import io.github.digitalsmile.gwent.profile.record.Score;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.gwent.tournament.collection.DeckProblem;
import io.github.digitalsmile.gwent.tournament.collection.Holdings;
import io.github.digitalsmile.gwent.tournament.control.Cup;
import io.github.digitalsmile.gwent.tournament.control.TournamentController;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.lineup.DossierDecks.Notes;
import io.github.digitalsmile.gwent.tournament.lineup.LineupSource;
import io.github.digitalsmile.gwent.tournament.lineup.ModernLineups;
import io.github.digitalsmile.gwent.tournament.play.PlayedSeries;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import io.github.digitalsmile.gwent.tournament.series.Series;
import io.github.digitalsmile.gwent.tournament.series.SeriesMatch;
import io.github.digitalsmile.gwent.tournament.series.Side;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicReference;

/// A Tournament Run being played (game-flow 7.3, ADR 0168): the Run, the Tournament Controller of its Cup,
/// and the player's Series. The screens ask it what comes next and tell it what the player did; it books
/// each of the player's Matches into the Record (the Rating and the Dossier at once, the Score with the
/// Run), and saves the Run after every Match and every Ban, and inside a Match when asked.
///
/// In a Modern Run (ADR 0183) the Characters entering a Cup take up their Collections and allowances, the
/// player's Lineup is checked against their Collection, and the Characters' Lineups are rebuilt from theirs.
///
/// The player sits in the first Seat of each of their Matches.
public final class RunSession {

    /// The player's engine player number.
    static final int PLAYER = 0;

    private final RunServices services;
    private final ExecutorService executor;
    private Run run;
    private Optional<TournamentController> controller = Optional.empty();
    /// The Characters' Lineups of the current Cup, built once for it.
    private Optional<LineupSource> lineups = Optional.empty();
    private Optional<FinishedSeries> last = Optional.empty();

    /// A session of `run`, its Characters' Series on `executor`; a Run in a Cup starts its other Series.
    public RunSession(Run run, RunServices services, ExecutorService executor) {
        this.run = Objects.requireNonNull(run, "run");
        this.services = Objects.requireNonNull(services, "services");
        this.executor = Objects.requireNonNull(executor, "executor");
        run.current().ifPresent(current -> startController(current.cup()));
    }

    /// The Run as it stands, the Cup as far as its other Series have got.
    public synchronized Run run() {
        return controller.map(found -> run.withCurrent(current().withCup(found.cup()))).orElse(run);
    }

    /// Keeps the Run as it stands.
    public synchronized void save() {
        services.runs().save(run());
    }

    /// Enters the Classic Run's next Cup, of `rules`, with the player's `lineup`.
    public synchronized void enter(CupRules rules, Lineup lineup) {
        enter(rules, OffFaction.NONE, lineup);
    }

    /// Enters the Run's next Cup, of `rules` and played under `offFaction`, with the player's `lineup`. In a
    /// Modern Run the Characters of its field that hold nothing yet take up their Collections and allowances.
    ///
    /// @throws IllegalArgumentException when a Classic Cup is not under `none`, or a deck of a Modern `lineup`
    ///                                  is not legal for the player or not within their Collection
    public synchronized void enter(CupRules rules, OffFaction offFaction, Lineup lineup) {
        var cup = Cup.create(rules, services.roster(), services.calibration(), run.nextCupSeed());
        var next = run;
        if (run.mode() == Mode.MODERN) {
            var holdings = run.holdings().orElseThrow().entered(cup.characters(), services::collection);
            var problems = new ArrayList<String>();
            for (var deck : lineup.decks()) {
                var found = problems(holdings, deck, offFaction);
                if (!found.isEmpty()) {
                    problems.add(deck.id() + ": " + found);
                }
            }
            if (!problems.isEmpty()) {
                throw new IllegalArgumentException("the Lineup cannot be registered: " + problems);
            }
            next = next.withHoldings(holdings);
        } else if (offFaction != OffFaction.NONE) {
            throw new IllegalArgumentException("a Classic Cup is played under none, not " + offFaction.word());
        }
        run = next.enter(CurrentCup.entered(cup, lineup, offFaction));
        startController(cup);
        save();
    }

    /// What keeps the player's `deck` out of a Cup of this Modern Run played under `offFaction`: the deck rules
    /// at the player's allowance, and their Collection (ADR 0183); empty when nothing does.
    ///
    /// @throws IllegalStateException in a Classic Run
    public synchronized List<DeckProblem> problems(PredefinedDeck deck, OffFaction offFaction) {
        return problems(run.holdings().orElseThrow(() -> new IllegalStateException("a Classic Run holds no Collection")),
                deck, offFaction);
    }

    private List<DeckProblem> problems(Holdings holdings, PredefinedDeck deck, OffFaction offFaction) {
        return services.deckCheck().problems(deck.deck(services.engine().catalog()), holdings.player(), offFaction);
    }

    /// Waits until the Cup's other Series have caught up: the player's Series is due, or the Cup is over.
    public void awaitOthers() throws InterruptedException {
        TournamentController found;
        synchronized (this) {
            found = controller.orElseThrow(() -> new IllegalStateException("the Run is in no Cup"));
        }
        found.awaitOthers();
    }

    /// The player's Series that is due, if one is.
    public synchronized Optional<Fixture> playerFixture() {
        return controller.flatMap(found -> found.cup().playerSeries());
    }

    /// What the Character the player meets next has in its Dossier (game-flow 7.3, the Run hub: "the next
    /// opponent with Tier, Dossier and last known deck", ADR 0178); empty when no Series of the player's is due.
    public synchronized Optional<Notes> notes() {
        return playerFixture().map(fixture -> services.dossierDecks().notes(
                record().dossier(PlayerSeries.opponent(fixture).id()), current().lineup()));
    }

    /// The player's Series as it stands, begun if it was not: the Lineups registered and the Character's
    /// Bans made.
    ///
    /// @throws IllegalStateException when no Series of the player's is due
    public synchronized Series series() {
        var current = current();
        if (current.series().isPresent()) {
            return current.series().get();
        }
        var fixture = fixture();
        var dossier = record().dossier(PlayerSeries.opponent(fixture).id());
        var begun = playerSeries().begin(cup(), fixture, current.lineup(), dossier);
        run = run.withCurrent(current.withSeries(begun, 0, 0));
        save();
        return begun;
    }

    /// The player bans the deck `deck` of the Character's Lineup.
    public synchronized void ban(String deck) {
        var next = series().ban(PlayerSeries.side(fixture()), deck);
        run = run.withCurrent(current().withSeries(next, 0, 0));
        save();
    }

    /// The player's next Match, the player on `deck`: a saved Match in progress when there is one, its decks
    /// kept.
    ///
    /// @throws IllegalArgumentException when the player has not still to win with `deck`
    public synchronized MatchPlan nextMatch(PredefinedDeck deck) {
        var fixture = fixture();
        var now = series();
        var saved = current().match();
        if (saved.isPresent()) {
            var match = saved.get();
            var side = PlayerSeries.side(fixture);
            var mine = now.lineup(side).find(match.playerDeck()).orElseThrow();
            var theirs = now.lineup(side.other()).find(match.opponentDeck()).orElseThrow();
            return new MatchPlan(match.replay().seed(), mine, theirs, PlayerSeries.opponent(fixture).withDeck(theirs),
                    saved);
        }
        if (now.remaining(PlayerSeries.side(fixture)).find(deck.id()).isEmpty()) {
            throw new IllegalArgumentException("the player has no deck " + deck.id() + " left to win with");
        }
        var theirs = playerSeries().opponentDeck(now, fixture);
        return new MatchPlan(PlayerSeries.matchSeed(cup(), fixture, now), deck, theirs,
                PlayerSeries.opponent(fixture).withDeck(theirs), Optional.empty());
    }

    /// Keeps the Match being played as it stands, so the Run goes on inside it (Save and exit).
    public synchronized void progress(MatchPlan plan, Replay sofar) {
        run = run.withCurrent(current().withMatch(Optional.of(new MatchInProgress(plan.playerDeck().id(),
                plan.opponentDeck().id(), sofar))));
        save();
    }

    /// The player's Match of `plan` ended as `replay` shows, played at `difficulty`: the Rating and the
    /// Character's Dossier move in the Record, the Match joins the Run and the Series, the Series' end is
    /// recorded in the Cup, and the Run is saved.
    ///
    /// @return what the Record booked: the Match's Score and the Rating's move
    public synchronized Booked played(MatchPlan plan, Replay replay, Difficulty difficulty) {
        var fixture = fixture();
        var side = PlayerSeries.side(fixture);
        var reader = services.reader();
        var mine = reader.read(replay, PLAYER);
        var theirs = reader.read(replay, 1 - PLAYER);
        var report = new MatchReport(run.mode(), plan.opponent(), plan.playerDeck().faction(), mine, difficulty, false,
                services.calibration().eloOf(plan.opponent()));
        var booked = rate(report);
        var band = booked.before().band();
        int opponentPoints = new Score(band, Result.of(theirs), Difficulty.NORMAL, false, theirs.margin()).points();
        var result = Result.of(mine);
        Optional<Side> winner = result.won() ? Optional.of(side)
                : result.lost() ? Optional.of(side.other()) : Optional.empty();
        var match = side == Side.A ? new SeriesMatch(plan.playerDeck().id(), plan.opponentDeck().id(), winner)
                : new SeriesMatch(plan.opponentDeck().id(), plan.playerDeck().id(), winner);
        var next = series().play(match);
        run = run.played(new RunMatch(plan.playerDeck().faction(), booked.score().points(), result.won()));
        var current = current().withSeries(next, booked.score().points(), opponentPoints);
        if (next.over()) {
            int pointsA = side == Side.A ? current.playerPoints() : current.opponentPoints();
            int pointsB = side == Side.A ? current.opponentPoints() : current.playerPoints();
            var outcome = new SeriesOutcome(next.winner().orElseThrow(), next.wins(Side.A), next.wins(Side.B), pointsA,
                    pointsB);
            controller.orElseThrow().record(fixture, outcome);
            last = Optional.of(new FinishedSeries(fixture, next));
            current = current.withoutSeries().withCup(controller.orElseThrow().cup());
        }
        run = run.withCurrent(current);
        save();
        return booked;
    }

    /// The Characters' Series of the Cup played so far, with their replays, in the order they ended (game-flow
    /// 7.3: "Every Match is watchable as a replay", ADR 0179). They live as long as the Cup is open: a Run taken
    /// up plays them again from the Cup's seed, and a finished Cup lets them go.
    public synchronized Map<Fixture, PlayedSeries> watched() {
        return controller.map(TournamentController::watched).orElse(Map.of());
    }

    /// The player's Series that ended last in this session, if one did.
    public synchronized Optional<FinishedSeries> lastSeries() {
        return last;
    }

    /// Whether the Cup is over: every Series of it played.
    public synchronized boolean cupOver() {
        return controller.map(found -> found.cup().over()).orElse(false);
    }

    /// Closes the Cup, which is over: its standings, the player's placing and bonus join the Run.
    public synchronized FinishedCup finishCup() {
        run = run().finishCup();
        controller.ifPresent(TournamentController::stop);
        controller = Optional.empty();
        lineups = Optional.empty();
        save();
        return run.finished().getLast();
    }

    /// Ends the Run between Cups at `at`: its Score goes to the ladder of its Mode, the Run joins the Record's
    /// finished Runs (ADR 0173), and the Run file is deleted.
    ///
    /// @return the Record after it
    public synchronized Record end(Instant at) {
        var finished = run.ended(at);
        var ended = services.profiles().update(profile -> profile.withRecord(Booking.end(profile.record(), finished)));
        services.runs().delete();
        return ended.record();
    }

    /// Stops the Cup's other Series, as when the game closes; the Run as saved goes on next time.
    public synchronized void stop() {
        controller.ifPresent(TournamentController::stop);
    }

    private Booked rate(MatchReport report) {
        var booked = new AtomicReference<Booked>();
        services.profiles().update(profile -> {
            booked.set(Booking.rate(profile.record(), report));
            return profile.withRecord(booked.get().record());
        });
        return booked.get();
    }

    /// The player's Record now; an empty one when there is none to read.
    public Record record() {
        return services.profiles().load() instanceof Found(Profile profile) ? profile.record() : Record.EMPTY;
    }

    private void startController(Cup cup) {
        var classic = services.lineups();
        var source = run.holdings().<LineupSource>map(holdings -> new ModernLineups(classic, services.characterDecks(),
                holdings, current().offFaction())).orElse(classic);
        lineups = Optional.of(source);
        var found = new TournamentController(cup, services.seriesPlayer().withLineups(source), services.points(),
                executor);
        controller = Optional.of(found);
        found.start();
    }

    private PlayerSeries playerSeries() {
        var source = lineups.orElseThrow(() -> new IllegalStateException("the Run is in no Cup"));
        return new PlayerSeries(source, services.choices(), services.dossierDecks());
    }

    private CurrentCup current() {
        return run.current().orElseThrow(() -> new IllegalStateException("the Run is in no Cup"));
    }

    private Cup cup() {
        return controller.orElseThrow(() -> new IllegalStateException("the Run is in no Cup")).cup();
    }

    private Fixture fixture() {
        return cup().playerSeries().orElseThrow(() -> new IllegalStateException("no Series of the player's is due"));
    }
}
