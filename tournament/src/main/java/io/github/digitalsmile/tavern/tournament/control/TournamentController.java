package io.github.digitalsmile.tavern.tournament.control;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.play.PlayedSeries;
import io.github.digitalsmile.tavern.tournament.play.SeriesPlayer;
import io.github.digitalsmile.tavern.tournament.score.SeriesPoints;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.ModernSeries;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.function.UnaryOperator;

/// Runs a Cup (game-flow 7.3, ADR 0167): "Other Series are really played. The Tournament Controller runs
/// them on headless Match Hosts in background threads during the player's own Series, from the Cup seed."
///
/// Every pending Series between two Characters is handed to `executor` as soon as the Bracket schedules
/// it; its outcome is recorded when it ends, which may schedule the next round. The player's own Series is
/// recorded by whoever plays it ([#record]). Once the player is out of a knockout, the rest of the Cup
/// plays itself. A multiplayer Cup (ADR 0202) is the same with several people: each Series a person plays is
/// recorded by the lobby that hosts it, and [#listen] hears every change. A Series that breaks goes to the
/// higher seed without points, is logged as an error and is kept in [#failures()]; none should (ADR 0147,
/// ADR 0207).
///
/// In a Modern Cup (ADR 0185) the controller holds what every entrant holds. A Characters' Series is played on
/// Lineups rebuilt from their cards as it begins, for the Stakes its Characters put on it; its end moves the
/// loser's Stake to the winner and grows the winner's allowance ([ModernSeries]). A Character's cards change
/// only through its own Series, and a round begins once the one before it is over, so a Cup still plays the
/// same from its seed whichever thread ends first. A Series that breaks moves no card.
public final class TournamentController {

    private static final Logger LOG = System.getLogger(TournamentController.class.getName());

    private final SeriesPlayer player;
    private final SeriesPoints points;
    private final ExecutorService executor;
    private final Map<Fixture, Future<?>> running = new HashMap<>();
    private final Map<Fixture, PlayedSeries> watched = new LinkedHashMap<>();
    private final List<String> failures = new ArrayList<>();
    private final Optional<ModernSeries> modern;
    private Cup cup;
    private Optional<Holdings> holdings;
    private Runnable changed = () -> {
    };
    private boolean stopped;

    /// A Classic Cup's.
    ///
    /// @param cup      the Cup as it stands
    /// @param player   plays a Series between two Characters
    /// @param points   counts a played Series
    /// @param executor the background threads the Characters' Series run on
    public TournamentController(Cup cup, SeriesPlayer player, SeriesPoints points, ExecutorService executor) {
        this(cup, Optional.empty(), Optional.empty(), player, points, executor);
    }

    /// A Modern Cup's, its entrants holding `holdings`, its Series played as `modern` says.
    public TournamentController(Cup cup, Holdings holdings, ModernSeries modern, SeriesPlayer player,
                                SeriesPoints points, ExecutorService executor) {
        this(cup, Optional.of(holdings), Optional.of(modern), player, points, executor);
    }

    private TournamentController(Cup cup, Optional<Holdings> holdings, Optional<ModernSeries> modern,
                                 SeriesPlayer player, SeriesPoints points, ExecutorService executor) {
        this.cup = Objects.requireNonNull(cup, "cup");
        this.holdings = Objects.requireNonNull(holdings, "holdings");
        this.modern = Objects.requireNonNull(modern, "modern");
        this.player = Objects.requireNonNull(player, "player");
        this.points = Objects.requireNonNull(points, "points");
        this.executor = Objects.requireNonNull(executor, "executor");
    }

    /// The Cup as it stands.
    public synchronized Cup cup() {
        return cup;
    }

    /// The Cup and what its entrants hold, as they stand together.
    public synchronized CupState state() {
        return new CupState(cup, holdings);
    }

    /// What the entrants of a Modern Cup hold now; empty in Classic.
    public synchronized Optional<Holdings> holdings() {
        return holdings;
    }

    /// Changes what the entrants hold by `change`: the player's Pot or repair (ADR 0185).
    ///
    /// @throws IllegalStateException in a Classic Cup
    public synchronized void update(UnaryOperator<Holdings> change) {
        holdings = Optional.of(change.apply(holdings.orElseThrow(() -> new IllegalStateException("a Classic Cup"))));
    }

    /// Calls `listener` after every Series recorded, while holding the controller: it must not block (a lobby
    /// posts to its thread).
    public synchronized void listen(Runnable listener) {
        changed = Objects.requireNonNull(listener, "listener");
    }

    /// Starts every pending Series between two Characters that is not running yet; nothing once stopped.
    public synchronized void start() {
        if (stopped) {
            return;
        }
        for (var fixture : cup.othersPending()) {
            if (!running.containsKey(fixture)) {
                running.put(fixture, executor.submit(() -> play(fixture)));
            }
        }
    }

    /// Records a person's Series (the player's, or one of a multiplayer Cup), and starts what that schedules.
    ///
    /// @throws IllegalArgumentException when it is not a person's pending Series
    public synchronized void record(Fixture fixture, SeriesOutcome outcome) {
        record(fixture, outcome, new Escrow.Unstaked(Escrow.Why.STAKES_OFF));
    }

    /// Records a person's Series, played for `escrow`, and starts what that schedules; in Modern its end
    /// moves the Stake and grows the winner's allowance.
    ///
    /// @throws IllegalArgumentException when it is not a person's pending Series
    public synchronized void record(Fixture fixture, SeriesOutcome outcome, Escrow escrow) {
        if (!cup.peoplesPending().contains(fixture)) {
            throw new IllegalArgumentException("not a person's pending Series: " + fixture);
        }
        cup = cup.record(fixture, outcome);
        settle(fixture, escrow, outcome);
        start();
        notifyAll();
        changed.run();
    }

    /// Waits until no Series between Characters is pending or running: the round waits on the player, or
    /// the Cup is over.
    public synchronized void awaitOthers() throws InterruptedException {
        while (!running.isEmpty()) {
            wait();
        }
    }

    /// The Characters' Series played so far, with their replays, in the order they ended.
    public synchronized Map<Fixture, PlayedSeries> watched() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(watched));
    }

    /// What went wrong in the Series that broke.
    public synchronized List<String> failures() {
        return List.copyOf(failures);
    }

    /// Stops the Series still running, and starts none after: a Series recorded later schedules nothing here. The
    /// Cup goes on from where it stands when a new controller runs it again (a Run taken up, a hosted Cup loaded,
    /// ADR 0232).
    public synchronized void stop() {
        stopped = true;
        running.values().forEach(future -> future.cancel(true));
        running.clear();
        notifyAll();
    }

    private void play(Fixture fixture) {
        var a = character(fixture.a());
        var b = character(fixture.b());
        SeriesOutcome outcome;
        PlayedSeries played = null;
        long seed;
        Optional<Holdings> now;
        synchronized (this) {
            seed = cup.seriesSeed(fixture);
            now = holdings;
        }
        Escrow escrow = new Escrow.Unstaked(Escrow.Why.STAKES_OFF);
        try {
            var format = cup().rules().format();
            if (modern.isPresent()) {
                var prepared = modern.get().prepare(now.orElseThrow(), a, b, format.lineup());
                escrow = prepared.escrow();
                played = player.play(a, b, prepared.a(), prepared.b(), format, seed);
            } else {
                played = player.play(a, b, format, seed);
            }
            outcome = points.outcome(played, a.tier(), b.tier());
        } catch (RuntimeException e) {
            outcome = new SeriesOutcome(Side.A, 0, 0, 0, 0);
            escrow = new Escrow.Unstaked(Escrow.Why.STAKES_OFF);
            LOG.log(Level.ERROR, "the Series " + fixture + " broke; it goes to the higher seed", e);
            synchronized (this) {
                failures.add(fixture + ": " + e);
            }
        }
        synchronized (this) {
            if (running.remove(fixture) == null) {
                return;
            }
            if (played != null) {
                watched.put(fixture, played);
            }
            cup = cup.record(fixture, outcome);
            settle(fixture, escrow, outcome);
            start();
            notifyAll();
            changed.run();
        }
    }

    private void settle(Fixture fixture, Escrow escrow, SeriesOutcome outcome) {
        if (modern.isPresent()) {
            holdings = Optional.of(modern.get().settle(holdings.orElseThrow(), fixture, escrow, outcome));
        }
    }

    private static CharacterProfile character(Entrant entrant) {
        return switch (entrant) {
            case Entrant.Seated(var character) -> character;
            case Entrant.Player(), Entrant.Person _, Entrant.Bye() ->
                    throw new IllegalArgumentException("the player's Series is not played here");
        };
    }
}
