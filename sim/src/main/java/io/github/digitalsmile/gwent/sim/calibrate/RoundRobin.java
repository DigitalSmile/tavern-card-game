package io.github.digitalsmile.gwent.sim.calibrate;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.sim.calibrate.progress.BrokenGame;
import io.github.digitalsmile.gwent.sim.calibrate.progress.Progress;
import io.github.digitalsmile.gwent.sim.calibrate.schedule.GameScheduler;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.IntConsumer;

/// Every entrant against every other (game-flow 2.5, ADR 0107): `matches` games a pair, the seats
/// alternating so each starts half of them, on a fixed set of seeds drawn from `seed`. Matches run in
/// parallel on the engine itself (no host: nothing here is a player), one game a task and the dearest
/// pairs first ([GameScheduler], ADR 0174), and the tally is summed in match order, so a round-robin is a
/// function of its arguments. A game that breaks (an exception, or no
/// result within [#MAX_ACTIONS]) is left out of the tally and told to the progress (ADR 0147).
public final class RoundRobin {

    /// Safety cap on actions per match.
    static final int MAX_ACTIONS = 10_000;

    private final Engine engine;
    private final List<Contestant> entrants;
    private final Progress progress;
    private final GameScheduler scheduler;

    public RoundRobin(Engine engine, List<Contestant> entrants) {
        this(engine, entrants, Progress.NONE);
    }

    /// A round-robin of `entrants` that tells `progress` how far each run has got.
    public RoundRobin(Engine engine, List<Contestant> entrants, Progress progress) {
        this(engine, entrants, progress, GameScheduler.standard());
    }

    /// A round-robin of `entrants` whose games `scheduler` runs.
    public RoundRobin(Engine engine, List<Contestant> entrants, Progress progress, GameScheduler scheduler) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.progress = Objects.requireNonNull(progress, "progress");
        this.entrants = List.copyOf(entrants);
        if (this.entrants.size() < 2) {
            throw new IllegalArgumentException("a round-robin needs two entrants");
        }
    }

    /// One game's outcome: who was where, who won (-1 a draw, -2 broken), and the cards each played.
    private record Game(int first, int second, int winner, int[] firstPlays, int[] secondPlays) {
    }

    /// Plays `matches` games for every pair; `progress` hears each finished game's number.
    public Tally run(int matches, long seed, IntConsumer progress) {
        return run(matches, seed, progress, (_, _) -> true);
    }

    /// Plays `matches` games for every pair `play` lets through (the others stay empty); `progress`
    /// hears each finished game's number. A pair's games are the same whichever pairs are played.
    public Tally run(int matches, long seed, IntConsumer progress, BiPredicate<Integer, Integer> play) {
        int n = entrants.size();
        var pairs = new ArrayList<int[]>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                if (play.test(i, j)) {
                    pairs.add(new int[]{i, j, i * n + j});
                }
            }
        }
        int total = pairs.size() * matches;
        this.progress.started(total);
        var seeds = Pcg32.seeded(seed);
        long[] drawn = new long[matches];
        for (int k = 0; k < matches; k++) {
            drawn[k] = seeds.nextLong();
        }
        double[] costs = new double[total];
        for (int index = 0; index < total; index++) {
            var pair = pairs.get(index / matches);
            costs[index] = entrants.get(pair[0]).cost() + entrants.get(pair[1]).cost();
        }
        var games = scheduler.run(costs, index -> {
            var pair = pairs.get(index / matches);
            int k = index % matches;
            boolean swap = k % 2 == 1;
            var game = play(swap ? pair[1] : pair[0], swap ? pair[0] : pair[1], drawn[k] ^ pair[2] * 0x9E37_79B9L);
            progress.accept(index);
            this.progress.played();
            return game;
        });
        var tally = Tally.empty(entrants.stream().map(Contestant::id).toList());
        int failures = 0;
        for (var game : games) {
            if (game.winner() == -2) {
                failures++;
                continue;
            }
            int a = game.first();
            int b = game.second();
            tally.games()[a][b]++;
            tally.games()[b][a]++;
            double scoreA = game.winner() == -1 ? 0.5 : game.winner() == 0 ? 1 : 0;
            tally.points()[a][b] += scoreA;
            tally.points()[b][a] += 1 - scoreA;
            count(tally.cards().get(a), entrants.get(a), game.firstPlays(), scoreA);
            count(tally.cards().get(b), entrants.get(b), game.secondPlays(), 1 - scoreA);
        }
        return new Tally(tally.names(), tally.games(), tally.points(), tally.cards(), failures);
    }

    /// Counts the deck's own cards `plays` holds once each, with the points the game gave.
    private static void count(Map<Integer, int[]> cards, Contestant entrant, int[] plays, double score) {
        var own = new HashSet<Integer>();
        entrant.deck().cards().forEach(card -> own.add(card.id()));
        var seen = new HashSet<Integer>();
        for (int card : plays) {
            if (own.contains(card) && seen.add(card)) {
                var counts = cards.computeIfAbsent(card, _ -> new int[2]);
                counts[0]++;
                counts[1] += (int) Math.round(score * 2);
            }
        }
        var all = cards.computeIfAbsent(0, _ -> new int[2]);
        all[0]++;
        all[1] += (int) Math.round(score * 2);
    }

    private Game play(int first, int second, long seed) {
        var a = entrants.get(first);
        var b = entrants.get(second);
        try {
            var state = engine.newMatch(new MatchSetup(RuleSet.STANDARD, seed, a.deck(), b.deck())).state();
            var agents = new Agent[]{a.agents().create(engine, seed * 31 + 1), b.agents().create(engine, seed * 31 + 2)};
            int actions = 0;
            while (!state.isOver() && actions++ < MAX_ACTIONS) {
                engine.apply(state, agents[state.activePlayer()].choose(state, engine.legalActions(state)));
            }
            if (!state.isOver()) {
                progress.broken(new BrokenGame(a.id(), b.id(), seed, "no result after " + MAX_ACTIONS + " actions"));
                return new Game(first, second, -2, new int[0], new int[0]);
            }
            return new Game(first, second, state.result().orElseThrow().winner(), state.plays(0), state.plays(1));
        } catch (RuntimeException e) {
            progress.broken(BrokenGame.of(a.id(), b.id(), seed, e));
            return new Game(first, second, -2, new int[0], new int[0]);
        }
    }
}
