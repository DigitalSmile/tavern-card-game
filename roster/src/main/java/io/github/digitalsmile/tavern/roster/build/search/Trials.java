package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.ai.agent.AgentFactory;
import io.github.digitalsmile.tavern.ai.match.HeadlessMatch;
import io.github.digitalsmile.tavern.ai.match.HeadlessMatch.Options;
import io.github.digitalsmile.tavern.roster.concurrent.Waiting;
import io.github.digitalsmile.tavern.roster.concurrent.Waiting.Rethrown;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.random.SplitMix;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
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
/// The Matches run on `executor`, headless ([HeadlessMatch], the agents on the state itself), and the scores
/// add up in Match order, so they are the same whichever ends first.
///
/// @param engine   the rules and the cards
/// @param executor the threads the Matches run on
public record Trials(Engine engine, Executor executor) implements Scorer {

    /// The most actions a Match may take before it counts as broken.
    static final int MAX_ACTIONS = 5_000;

    /// How a trial waits for a Match: an interrupted wait gives up the trial, a failed Match fails it.
    private static final Waiting WAITING = new Waiting(_ -> new CancellationException("the trial was stopped"),
            Rethrown.NOTHING, cause -> new IllegalStateException("a trial failed", cause));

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
                long matchSeed = SplitMix.at(seed, i);
                games.add(CompletableFuture.supplyAsync(() -> play(deck, agents, opponent, first, matchSeed), executor));
            }
            futures.add(games);
        }
        return futures.stream().map(games -> games.stream().mapToDouble(WAITING::get).sum()
                / Math.max(1, matches)).toList();
    }

    /// One Match of `deck` against `opponent`, `deck` in the first Seat when `first`: 1 won, ½ drawn, 0 lost.
    double play(Deck deck, AgentFactory agents, Opponent opponent, boolean first, long seed) {
        try {
            var setup = first ? new MatchSetup(RuleSet.STANDARD, seed, deck, opponent.deck())
                    : new MatchSetup(RuleSet.STANDARD, seed, opponent.deck(), deck);
            var mine = agents.create(engine, seed * 31 + 1);
            var theirs = opponent.agents().create(engine, seed * 31 + 2);
            var played = first ? HeadlessMatch.play(engine, setup, mine, theirs, Options.onState(MAX_ACTIONS))
                    : HeadlessMatch.play(engine, setup, theirs, mine, Options.onState(MAX_ACTIONS));
            if (!played.over()) {
                return 0.5;
            }
            int winner = played.winner().orElseThrow();
            int me = first ? 0 : 1;
            return winner < 0 ? 0.5 : winner == me ? 1 : 0;
        } catch (RuntimeException _) {
            return 0.5;
        }
    }
}
