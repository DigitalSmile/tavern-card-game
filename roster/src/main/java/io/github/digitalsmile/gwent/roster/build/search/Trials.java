package io.github.digitalsmile.gwent.roster.build.search;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.ai.agent.AgentFactory;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.function.Function;

/// Headless Matches that tell decks apart (game-flow 3.3: "Test each candidate over 30–50 headless Matches
/// against a gauntlet", ADR 0187).
///
/// Every deck plays the same Matches: Match `i` is against the gauntlet's opponent `i mod n`, the deck in the
/// first Seat in the first round of opponents and in the second in the next, from the same seed, and the
/// opponent's agent is seeded alike. Only the deck and how its own player plays it differ, so a swap's effect
/// is not drowned in the luck of the draw. A Match counts 1 won, ½ drawn, 0 lost; one that breaks counts ½, so
/// it moves no deck either way.
///
/// The Matches run on `executor`, and the scores add up in Match order, so they are the same whichever ends
/// first.
///
/// @param engine   the rules and the cards
/// @param executor the threads the Matches run on
public record Trials(Engine engine, Executor executor) implements Scorer {

    /// The most actions a Match may take before it counts as broken.
    static final int MAX_ACTIONS = 5_000;

    public Trials {
        Objects.requireNonNull(engine, "engine");
        Objects.requireNonNull(executor, "executor");
    }

    @Override
    public List<Double> scores(List<Deck> decks, Function<Deck, AgentFactory> player, List<Opponent> gauntlet,
                               int matches, long seed) {
        if (gauntlet.isEmpty()) {
            throw new IllegalArgumentException("a trial needs an opponent");
        }
        var futures = new ArrayList<List<CompletableFuture<Double>>>();
        for (var deck : decks) {
            var agents = player.apply(deck);
            var games = new ArrayList<CompletableFuture<Double>>();
            for (int i = 0; i < matches; i++) {
                var opponent = gauntlet.get(i % gauntlet.size());
                boolean first = (i / gauntlet.size()) % 2 == 0;
                long matchSeed = Seeds.mix(seed, i);
                games.add(CompletableFuture.supplyAsync(() -> play(deck, agents, opponent, first, matchSeed), executor));
            }
            futures.add(games);
        }
        return futures.stream().map(games -> games.stream().mapToDouble(Trials::result).sum()
                / Math.max(1, matches)).toList();
    }

    /// The result of `game`, waiting for it; a wait that is interrupted gives up the trial.
    private static double result(CompletableFuture<Double> game) {
        try {
            return game.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException("the trial was stopped");
        } catch (ExecutionException e) {
            throw new IllegalStateException("a trial failed", e.getCause());
        }
    }

    /// One Match of `deck` against `opponent`, `deck` in the first Seat when `first`: 1 won, ½ drawn, 0 lost.
    double play(Deck deck, AgentFactory agents, Opponent opponent, boolean first, long seed) {
        try {
            var setup = first ? new MatchSetup(RuleSet.STANDARD, seed, deck, opponent.deck())
                    : new MatchSetup(RuleSet.STANDARD, seed, opponent.deck(), deck);
            var state = engine.newMatch(setup).state();
            var mine = agents.create(engine, seed * 31 + 1);
            var theirs = opponent.agents().create(engine, seed * 31 + 2);
            var seats = first ? new Agent[]{mine, theirs} : new Agent[]{theirs, mine};
            int actions = 0;
            while (!state.isOver() && actions++ < MAX_ACTIONS) {
                engine.apply(state, seats[state.activePlayer()].choose(state, engine.legalActions(state)));
            }
            if (!state.isOver()) {
                return 0.5;
            }
            int winner = state.result().orElseThrow().winner();
            int me = first ? 0 : 1;
            return winner < 0 ? 0.5 : winner == me ? 1 : 0;
        } catch (RuntimeException e) {
            return 0.5;
        }
    }
}
