package io.github.digitalsmile.gwent.net.lobby.server;

import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.series.DeckLabel;
import io.github.digitalsmile.gwent.net.lobby.series.MatchScore;
import io.github.digitalsmile.gwent.net.lobby.series.PlayedMatch;
import io.github.digitalsmile.gwent.net.lobby.series.SeriesResult;
import io.github.digitalsmile.gwent.net.lobby.series.SeriesStep;
import io.github.digitalsmile.gwent.net.lobby.series.SeriesView;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Scored;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.SeriesState;
import io.github.digitalsmile.gwent.net.server.HostThread;
import io.github.digitalsmile.gwent.net.server.MatchTable;
import io.github.digitalsmile.gwent.net.server.NoShowException;
import io.github.digitalsmile.gwent.net.server.Peer;
import io.github.digitalsmile.gwent.profile.record.Rating;
import io.github.digitalsmile.gwent.profile.record.RemoteScore;
import io.github.digitalsmile.gwent.profile.record.Result;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.roster.dossier.MatchRead;
import io.github.digitalsmile.gwent.roster.dossier.MatchReader;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.play.MatchSeeds;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import io.github.digitalsmile.gwent.tournament.series.Series;
import io.github.digitalsmile.gwent.tournament.series.SeriesMatch;
import io.github.digitalsmile.gwent.tournament.series.Side;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/// A Series between a lobby's two people over the network (game-flow 7.5, ADR 0200): Conquest as
/// `tournament.series.Series` counts it, the first entrant as its entrant A at the first Seat.
///
/// 1. **Bans.** Both Lineups are shown, and each entrant bans the format's count of the other's decks.
/// 2. **Picks.** Each entrant picks the deck of the next Match from those it has still to win with,
///    hidden from the other until both have; a single deck left is picked for them.
/// 3. **The Match** is played on a [MatchTable] over the entrants' lobby connections, with the game's
///    timers, the grace to reconnect and the no-show time. Each person gets the replay, their Score
///    against a Remote player and their multiplayer rating's move.
/// 4. A Match **forfeited** (a no-show, or away past the grace) is lost; two forfeits lose the Series.
///    A Match nobody came to is called again, a forfeit for both.
///
/// With a turn timer, a Ban or pick not made in its time ([#CHOICE_TIME] unless the lobby sets
/// another) is made for the entrant: the other's
/// first deck still standing, their own first deck left. Used on the lobby's thread only.
final class SeriesHost {

    /// The time to ban or pick when the game has a turn timer.
    static final Duration CHOICE_TIME = Duration.ofSeconds(60);

    private final Engine engine;
    private final GameSetup setup;
    private final Tables tables;
    private final HostThread thread;
    private final InstantSource time;
    private final List<Entrant> entrants;
    private final MatchReader reader;
    private final long seed;
    private final Duration choiceTime;
    private final SplittableRandom viewSeeds;
    private final Runnable changed;
    private final CompletableFuture<SeriesResult> result = new CompletableFuture<>();
    private final Map<Side, String> picks = new EnumMap<>(Side.class);
    private final List<PlayedMatch> played = new ArrayList<>();
    private final List<Replay> replays = new ArrayList<>();
    private final int[] forfeits = new int[2];
    private Series series;
    private SeriesStep step;
    private Optional<Instant> deadline = Optional.empty();
    private int choice;
    private int called;
    private Optional<MatchTable> table = Optional.empty();
    private Optional<Side> forfeitedTo = Optional.empty();
    private boolean abandoned;

    /// @param tables     how the Matches' tables are set: their rules and seeds
    /// @param seed       the Series' seed, from which every Match's comes
    /// @param choiceTime the time to ban or pick, when the game has a turn timer
    /// @param changed    called when an entrant's rating moved, so the lobby shows it
    SeriesHost(Engine engine, GameSetup setup, Tables tables, HostThread thread, InstantSource time,
               List<Entrant> entrants, long seed, Duration choiceTime, Runnable changed) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.setup = Objects.requireNonNull(setup, "setup");
        this.tables = Objects.requireNonNull(tables, "tables");
        this.thread = Objects.requireNonNull(thread, "thread");
        this.time = Objects.requireNonNull(time, "time");
        this.entrants = List.copyOf(entrants);
        if (this.entrants.size() != 2) {
            throw new IllegalArgumentException("a Series of " + this.entrants.size());
        }
        this.seed = seed;
        this.choiceTime = Objects.requireNonNull(choiceTime, "choiceTime");
        viewSeeds = new SplittableRandom(seed);
        this.changed = Objects.requireNonNull(changed, "changed");
        reader = new MatchReader(engine, engine.catalog());
        series = Series.of(setup.format(), lineup(Side.A), lineup(Side.B));
    }

    /// Starts the Series: the Bans, or the first picks.
    void start() {
        if (setup.format().bans() > 0) {
            choose(SeriesStep.BANS);
        } else {
            picks();
        }
    }

    CompletableFuture<SeriesResult> result() {
        return result;
    }

    boolean over() {
        return step == SeriesStep.OVER;
    }

    // ---------------------------------------------------------------- the entrants

    /// `entrant` bans `deck` of the other's Lineup; a Ban that cannot be is answered with the Series.
    void ban(Entrant entrant, String deck) {
        var side = side(entrant);
        if (step == SeriesStep.BANS && series.bansLeft(side)) {
            try {
                series = series.ban(side, deck);
            } catch (IllegalArgumentException | IllegalStateException _) {
                entrant.send(new SeriesState(view(entrant)));
                return;
            }
            if (series.bansDone()) {
                picks();
            } else {
                broadcast();
            }
        } else {
            entrant.send(new SeriesState(view(entrant)));
        }
    }

    /// `entrant` plays `deck` in the next Match; a pick that cannot be is answered with the Series.
    void pick(Entrant entrant, String deck) {
        var side = side(entrant);
        if (step == SeriesStep.PICKS && !picks.containsKey(side) && series.remaining(side).find(deck).isPresent()) {
            picks.put(side, deck);
            if (picks.size() == 2) {
                call();
            } else {
                broadcast();
            }
        } else {
            entrant.send(new SeriesState(view(entrant)));
        }
    }

    /// `entrant` came back, or opened a newer connection: they get the Series and their Seat.
    void connected(Entrant entrant) {
        entrant.send(new SeriesState(view(entrant)));
        table.filter(open -> !open.done()).ifPresent(open -> join(open, entrant));
    }

    /// `peer` left: their Seat waits for them, for the grace.
    void left(Peer peer) {
        table.ifPresent(open -> open.left(peer));
    }

    /// Whether `peer` plays the Match on.
    boolean seats(Peer peer) {
        return table.map(open -> open.seats(peer)).orElse(false);
    }

    void act(Peer peer, int sequence, Action action) {
        table.orElseThrow().act(peer, sequence, action);
    }

    void concede(Peer peer) {
        table.orElseThrow().concede(peer);
    }

    /// The lobby closed: the Match and the Series end where they are.
    void abandon(Throwable why) {
        abandoned = true;
        table.ifPresent(open -> open.abandon(why));
        result.completeExceptionally(why);
    }

    // ---------------------------------------------------------------- the steps

    /// Asks every entrant for the Ban or pick of `next`, with its time when the game has a turn timer.
    private void choose(SeriesStep next) {
        step = next;
        int asked = ++choice;
        deadline = Optional.empty();
        if (setup.timers().turn().isPresent()) {
            deadline = Optional.of(time.instant().plus(choiceTime));
            thread.later(choiceTime, () -> {
                if (choice == asked && !abandoned) {
                    chooseForThem();
                }
            });
        }
        broadcast();
    }

    /// The time to ban or pick ran out: it is made for whoever has not.
    private void chooseForThem() {
        switch (step) {
            case BANS -> {
                for (var side : Side.values()) {
                    while (series.bansLeft(side)) {
                        var target = side.other();
                        var standing = series.lineup(target).decks().stream().map(PredefinedDeck::id)
                                .filter(id -> !series.banned(target).contains(id)).findFirst().orElseThrow();
                        series = series.ban(side, standing);
                    }
                }
                picks();
            }
            case PICKS -> {
                for (var side : Side.values()) {
                    picks.putIfAbsent(side, series.remaining(side).decks().getFirst().id());
                }
                call();
            }
            case MATCH, OVER -> {
                // nothing to choose
            }
        }
    }

    /// The picks of the next Match; a single deck left is picked at once.
    private void picks() {
        picks.clear();
        for (var side : Side.values()) {
            var left = series.remaining(side);
            if (left.size() == 1) {
                picks.put(side, left.decks().getFirst().id());
            }
        }
        if (picks.size() == 2) {
            call();
        } else {
            choose(SeriesStep.PICKS);
        }
    }

    /// Calls the Match of the picked decks: its table opens and the entrants here take their Seats.
    private void call() {
        step = SeriesStep.MATCH;
        choice++;
        deadline = Optional.empty();
        var matchSetup = new MatchSetup(RuleSet.STANDARD, MatchSeeds.of(seed, called++), deck(Side.A), deck(Side.B));
        var open = tables.table(engine, matchSetup)
                .remote(Seat.FIRST, entrants.get(0).id())
                .remote(Seat.SECOND, entrants.get(1).id())
                .timers(setup.timers())
                .viewSeed(viewSeeds.nextLong())
                .open(thread);
        table = Optional.of(open);
        broadcast();
        entrants.stream().filter(Entrant::present).forEach(entrant -> join(open, entrant));
        open.finished().whenComplete((replay, error) -> thread.post(() -> ended(open, replay, error)));
    }

    private void join(MatchTable open, Entrant entrant) {
        entrant.peer().ifPresent(peer -> open.join(entrant.id(), peer));
    }

    private void ended(MatchTable open, Replay replay, Throwable error) {
        if (abandoned || table.orElse(null) != open) {
            return;
        }
        table = Optional.empty();
        var cause = error instanceof CompletionException wrapped ? wrapped.getCause() : error;
        if (cause instanceof NoShowException) {
            // nobody came: a forfeit each, and the Match is called again
            forfeits[0]++;
            forfeits[1]++;
            if (!decided()) {
                call();
            }
            return;
        }
        if (cause != null) {
            abandon(cause);
            return;
        }
        var reads = List.of(reader.read(replay, 0), reader.read(replay, 1));
        Optional<Side> winner = reads.get(0).won() ? Optional.of(Side.A)
                : reads.get(1).won() ? Optional.of(Side.B) : Optional.empty();
        var forfeiting = open.forfeited();
        forfeiting.forEach(seat -> forfeits[seat.player()]++);
        int index = played.size();
        series = series.play(new SeriesMatch(picks.get(Side.A), picks.get(Side.B), winner));
        played.add(new PlayedMatch(picks.get(Side.A), picks.get(Side.B), winner.map(Side::ordinal),
                !forfeiting.isEmpty()));
        replays.add(replay);
        score(index, reads);
        if (!decided()) {
            if (series.over()) {
                finish();
            } else {
                picks();
            }
        }
    }

    /// Each person's Score against the other and their ratings' move, from the ratings before it.
    private void score(int index, List<MatchRead> reads) {
        int[] before = {entrants.get(0).rating(), entrants.get(1).rating()};
        for (int i = 0; i < 2; i++) {
            var result = Result.of(reads.get(i));
            var score = new RemoteScore(before[i], before[1 - i], result, reads.get(i).margin());
            int after = new Rating(before[i]).after(before[1 - i], result).elo();
            entrants.get(i).rating(after);
            entrants.get(i).send(new Scored(new MatchScore(index, result, score.points(),
                    (int) Math.round(100 * score.factor()), before[i], after)));
        }
        changed.run();
    }

    /// Whether two forfeits decided the Series; it is over then.
    private boolean decided() {
        boolean a = forfeits[0] >= 2;
        boolean b = forfeits[1] >= 2;
        if (!a && !b) {
            return false;
        }
        forfeitedTo = a && b ? Optional.empty() : Optional.of(a ? Side.B : Side.A);
        finish();
        return true;
    }

    private void finish() {
        step = SeriesStep.OVER;
        deadline = Optional.empty();
        broadcast();
        result.complete(new SeriesResult(winner(), played, replays, List.of(forfeits[0], forfeits[1])));
    }

    private Optional<Integer> winner() {
        if (forfeits[0] >= 2 || forfeits[1] >= 2) {
            return forfeitedTo.map(Side::ordinal);
        }
        return series.winner().map(Side::ordinal);
    }

    // ---------------------------------------------------------------- views

    void broadcast() {
        entrants.forEach(entrant -> entrant.send(new SeriesState(view(entrant))));
    }

    SeriesView view(Entrant you) {
        var side = side(you);
        List<Boolean> chosen = switch (step) {
            case BANS -> List.of(!series.bansLeft(Side.A), !series.bansLeft(Side.B));
            case PICKS -> List.of(picks.containsKey(Side.A), picks.containsKey(Side.B));
            case MATCH, OVER -> List.of(true, true);
        };
        var left = deadline.map(end -> {
            var remaining = Duration.between(time.instant(), end);
            return remaining.isNegative() ? Duration.ZERO : remaining;
        });
        return new SeriesView(setup.format(), List.of(labels(Side.A), labels(Side.B)),
                List.of(series.banned(Side.A), series.banned(Side.B)), played, step, side.ordinal(), chosen,
                step == SeriesStep.PICKS ? Optional.ofNullable(picks.get(side)) : Optional.empty(), left,
                step == SeriesStep.OVER ? winner() : Optional.empty(), List.of(forfeits[0], forfeits[1]));
    }

    private List<DeckLabel> labels(Side side) {
        return series.lineup(side).decks().stream().map(DeckLabel::of).toList();
    }

    private Side side(Entrant entrant) {
        int index = entrants.indexOf(entrant);
        if (index < 0) {
            throw new IllegalArgumentException(entrant.name() + " is not in the Series");
        }
        return Side.values()[index];
    }

    private Lineup lineup(Side side) {
        return entrants.get(side.ordinal()).lineup().orElseThrow();
    }

    private Deck deck(Side side) {
        return series.lineup(side).find(picks.get(side)).orElseThrow().deck(engine.catalog());
    }

    /// How the Series' tables are made: the lobby's rules for the grace, the no-show time and the
    /// views' checks.
    @FunctionalInterface
    interface Tables {

        MatchTable.Builder table(Engine engine, MatchSetup setup);
    }
}
