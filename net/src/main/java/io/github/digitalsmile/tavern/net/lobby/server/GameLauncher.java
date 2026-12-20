package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.cup.CupResult;
import io.github.digitalsmile.tavern.net.lobby.run.RunSupport;
import io.github.digitalsmile.tavern.net.lobby.save.SavedGame;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesResult;
import io.github.digitalsmile.tavern.net.server.HostThread;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.series.Lineup;

import java.time.Duration;
import java.time.InstantSource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;

/// What a lobby plays once every Lineup is in (ADR 0200, ADR 0202): a Series between its two people
/// ([SeriesHost]), each one numbered from 0, or a Cup of its people and the Characters the host added ([CupHost]),
/// with each additional Cup of a `run` seeded from its predecessor. It completes the lobby's futures as the first
/// Lineups, each Series and each Cup come in. Used on the lobby's thread only; the futures may be waited on from anywhere.
final class GameLauncher {

    private final Engine engine;
    private final GameSetup setup;
    private final SeriesHost.Tables tables;
    private final HostThread thread;
    private final InstantSource time;
    private final LobbyGathering gathering;
    private final Calibration calibration;
    private final SplittableRandom seeds;
    private final CharacterPlay play;
    private final ExecutorService workers;
    private final Duration choiceTime;
    private final Optional<RunSupport> support;
    private final Runnable changed;
    private final CompletableFuture<List<Lineup>> lineups = new CompletableFuture<>();
    private final Map<Integer, CompletableFuture<SeriesResult>> results = new ConcurrentHashMap<>();
    private final Map<Integer, CompletableFuture<CupResult>> cupResults = new ConcurrentHashMap<>();
    private Optional<Game> game = Optional.empty();
    private Optional<CupHost> cup = Optional.empty();
    private int seriesPlayed;
    private int cupsPlayed;
    private volatile Throwable stopped;

    /// @param tables     how the Matches' tables are set
    /// @param seeds      the lobby's draws, one seed for each Series or Cup
    /// @param play       how the Characters play
    /// @param workers    where a Cup's Characters' Series are played
    /// @param choiceTime the time to ban or pick, when the game has a turn timer
    /// @param support    what a `run` works with; empty when the host plays none
    /// @param changed    called when the lobby's view changed, so everyone sees it
    GameLauncher(Engine engine, GameSetup setup, SeriesHost.Tables tables, HostThread thread, InstantSource time,
                 LobbyGathering gathering, Calibration calibration, SplittableRandom seeds, CharacterPlay play,
                 ExecutorService workers, Duration choiceTime, Optional<RunSupport> support, Runnable changed) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.setup = Objects.requireNonNull(setup, "setup");
        this.tables = Objects.requireNonNull(tables, "tables");
        this.thread = Objects.requireNonNull(thread, "thread");
        this.time = Objects.requireNonNull(time, "time");
        this.gathering = Objects.requireNonNull(gathering, "gathering");
        this.calibration = Objects.requireNonNull(calibration, "calibration");
        this.seeds = Objects.requireNonNull(seeds, "seeds");
        this.play = Objects.requireNonNull(play, "play");
        this.workers = Objects.requireNonNull(workers, "workers");
        this.choiceTime = Objects.requireNonNull(choiceTime, "choiceTime");
        this.support = Objects.requireNonNull(support, "support");
        this.changed = Objects.requireNonNull(changed, "changed");
    }

    /// Completes with every entrant's Lineup, in the order they came, when the first Deck phase ends.
    CompletableFuture<List<Lineup>> lineups() {
        return lineups;
    }

    /// Completes with how the lobby's `number`th Series (from 0) ended.
    CompletableFuture<SeriesResult> series(int number) {
        return results.computeIfAbsent(number, _ -> new CompletableFuture<>());
    }

    /// Completes with how the lobby's `number`th Cup (from 0) ended.
    CompletableFuture<CupResult> cupResult(int number) {
        var result = cupResults.computeIfAbsent(number, _ -> new CompletableFuture<>());
        var failure = stopped;
        if (failure != null) {
            result.completeExceptionally(failure);
        }
        return result;
    }

    /// The Series or the Cup last started.
    Optional<Game> game() {
        return game;
    }

    /// The Cup, once it started.
    Optional<CupHost> cup() {
        return cup;
    }

    /// The final result of the lobby's current Cup, after it enters OVER.
    CupResult finishedCup() {
        return cup.orElseThrow().result().resultNow();
    }

    /// Every Lineup is in: the Series or the Cup begins, with carried Holdings in a continuing `run`.
    void play(Optional<Holdings> carried) {
        gathering.phase(LobbyPhase.PLAYING);
        var entrants = gathering.entrants();
        entrants.forEach(entrant -> entrant.again(Optional.empty()));
        lineups.complete(entrants.stream().map(entrant -> entrant.lineup().orElseThrow()).toList());
        if (!setup.oneSeries()) {
            long seed = carried.isPresent() ? new SplittableRandom(finishedCup().cup().seed()).split().nextLong()
                    : seeds.nextLong();
            startCup(new CupHost(engine, setup, tables, thread, time, entrants, gathering.characters(), calibration,
                    seed, play, workers, choiceTime, support, carried, changed));
            return;
        }
        changed.run();
        int number = seriesPlayed++;
        var host = new SeriesHost(engine, setup, tables, thread, time,
                entrants.stream().<Contender>map(Contender.Person::new).toList(), play, seeds.nextLong(), choiceTime,
                changed);
        game = Optional.of(host);
        host.result().whenComplete((result, error) -> thread.post(() -> {
            if (game.orElse(null) != host) {
                return;
            }
            if (error == null) {
                gathering.phase(LobbyPhase.OVER);
                changed.run();
                series(number).complete(result);
            } else {
                series(number).completeExceptionally(error);
            }
        }));
        host.start();
    }

    /// Every person of a saved game is back and ready (ADR 0232): its Cup goes on from `saved`, their decks found
    /// in `pool`.
    void resume(SavedGame.Cup saved, DeckPool pool) {
        gathering.phase(LobbyPhase.PLAYING);
        var entrants = gathering.entrants();
        lineups.complete(entrants.stream().map(entrant -> entrant.lineup().orElseThrow()).toList());
        startCup(CupHost.resume(engine, setup, tables, thread, time, entrants, gathering.characters(), play, workers,
                choiceTime, support, changed, saved, pool));
    }

    /// The owner pauses the Cup: completes with it as a save keeps it once its Series have stopped.
    CompletableFuture<SavedGame.Cup> pause() {
        return cup.orElseThrow(() -> new IllegalStateException("no Cup to pause")).pause();
    }

    private void startCup(CupHost host) {
        game = Optional.of(host);
        cup = Optional.of(host);
        var completion = cupResult(cupsPlayed++);
        host.result().whenComplete((result, error) -> thread.post(() -> {
            if (error == null) {
                gathering.phase(LobbyPhase.OVER);
                changed.run();
                completion.complete(result);
            } else {
                completion.completeExceptionally(error);
            }
        }));
        host.start();
    }

    /// The lobby closed or broke: the game ends where it is.
    void abandon(Throwable why) {
        game.ifPresent(host -> host.abandon(why));
    }

    /// The lobby closed or broke: every future not completed yet fails with `why`.
    void fail(Throwable why) {
        stopped = why;
        lineups.completeExceptionally(why);
        results.values().forEach(result -> result.completeExceptionally(why));
        cupResults.values().forEach(result -> result.completeExceptionally(why));
    }
}
