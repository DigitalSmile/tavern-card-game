package io.github.digitalsmile.gwent.tournament.control;

import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.play.PlayedSeries;
import io.github.digitalsmile.gwent.tournament.play.SeriesPlayer;
import io.github.digitalsmile.gwent.tournament.score.SeriesPoints;
import io.github.digitalsmile.gwent.tournament.series.Side;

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

/// Runs a Cup (game-flow 7.3, ADR 0167): "Other Series are really played. The Tournament Controller runs
/// them on headless Match Hosts in background threads during the player's own Series, from the Cup seed."
///
/// Every pending Series between two Characters is handed to `executor` as soon as the Bracket schedules
/// it; its outcome is recorded when it ends, which may schedule the next round. The player's own Series is
/// recorded by whoever plays it ([#record]). Once the player is out of a knockout, the rest of the Cup
/// plays itself. A Series that breaks goes to the higher seed without points and is kept in
/// [#failures()]; none should (ADR 0147).
public final class TournamentController {

    private final SeriesPlayer player;
    private final SeriesPoints points;
    private final ExecutorService executor;
    private final Map<Fixture, Future<?>> running = new HashMap<>();
    private final Map<Fixture, PlayedSeries> watched = new LinkedHashMap<>();
    private final List<String> failures = new ArrayList<>();
    private Cup cup;

    /// @param cup      the Cup as it stands
    /// @param player   plays a Series between two Characters
    /// @param points   counts a played Series
    /// @param executor the background threads the Characters' Series run on
    public TournamentController(Cup cup, SeriesPlayer player, SeriesPoints points, ExecutorService executor) {
        this.cup = Objects.requireNonNull(cup, "cup");
        this.player = Objects.requireNonNull(player, "player");
        this.points = Objects.requireNonNull(points, "points");
        this.executor = Objects.requireNonNull(executor, "executor");
    }

    /// The Cup as it stands.
    public synchronized Cup cup() {
        return cup;
    }

    /// Starts every pending Series between two Characters that is not running yet.
    public synchronized void start() {
        for (var fixture : cup.othersPending()) {
            if (!running.containsKey(fixture)) {
                running.put(fixture, executor.submit(() -> play(fixture)));
            }
        }
    }

    /// Records the player's own Series, and starts what that schedules.
    ///
    /// @throws IllegalArgumentException when it is not the player's pending Series
    public synchronized void record(Fixture fixture, SeriesOutcome outcome) {
        if (!cup.playerSeries().equals(Optional.of(fixture))) {
            throw new IllegalArgumentException("not the player's pending Series: " + fixture);
        }
        cup = cup.record(fixture, outcome);
        start();
        notifyAll();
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

    /// Stops the Series still running; their Cup goes on from where it stands when it is run again.
    public synchronized void stop() {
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
        synchronized (this) {
            seed = cup.seriesSeed(fixture);
        }
        try {
            played = player.play(a, b, cup().rules().format(), seed);
            outcome = points.outcome(played, a.tier(), b.tier());
        } catch (RuntimeException e) {
            outcome = new SeriesOutcome(Side.A, 0, 0, 0, 0);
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
            start();
            notifyAll();
        }
    }

    private static CharacterProfile character(Entrant entrant) {
        if (entrant instanceof Entrant.Seated(var character)) {
            return character;
        }
        throw new IllegalArgumentException("the player's Series is not played here");
    }
}
