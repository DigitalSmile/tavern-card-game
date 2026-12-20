package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.roster.character.NeutralProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.rating.Elo;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.sim.calibrate.progress.Progress;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SequencedMap;

/// Deck lists tried against the pool (ADR 0107): the neutral Profile on each variant plays every deck of
/// the pool but the one it would replace, both seats, and the variant's strength is the rating whose
/// expected score against those decks' ratings is the score it made. Every variant plays the same seeds
/// against each deck, so two variants of one deck compare game for game.
public final class DeckBench {

    private final Engine engine;
    private final CardCatalog catalog;
    private final List<PredefinedDeck> pool;
    private final Progress progress;

    public DeckBench(Engine engine, CardCatalog catalog, List<PredefinedDeck> pool) {
        this(engine, catalog, pool, Progress.NONE);
    }

    /// A bench whose round-robins tell `progress` how far they have got.
    public DeckBench(Engine engine, CardCatalog catalog, List<PredefinedDeck> pool, Progress progress) {
        this.progress = Objects.requireNonNull(progress, "progress");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.pool = List.copyOf(pool);
        if (this.pool.isEmpty()) {
            throw new IllegalArgumentException("a bench needs a pool");
        }
    }

    /// A variant's outcome.
    ///
    /// @param label  what the variant was called
    /// @param points the points it took (a draw ½)
    /// @param games  the games that ended
    /// @param rating its strength against the pool's ratings
    /// @param byDeck its score against each deck it met, in the pool's order
    /// @param cards  its cards' ratings (game-flow 2.5), by card id
    public record Result(String label, double points, int games, double rating, SequencedMap<String, Double> byDeck,
                         Map<Integer, Double> cards) {

        public Result {
            byDeck = Collections.unmodifiableSequencedMap(new LinkedHashMap<>(byDeck));
            cards = Map.copyOf(cards);
        }
    }

    /// A variant: `deck` under `label`.
    public record Variant(String label, PredefinedDeck deck) {

        public Variant {
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(deck, "deck");
        }
    }

    /// Each of `variants` against the pool, `games` a pair from `seed`, thinking with `budget`; a pool
    /// deck's rating comes from `ratings` (1500 when it has none).
    public List<Result> run(List<Variant> variants, Map<String, Double> ratings, Budget budget, int games, long seed) {
        var profile = new NeutralProfile(catalog);
        var field = new ArrayList<Contestant>();
        for (var deck : pool) {
            field.add(Contestant.neutral(profile, catalog, deck, budget, deck.id()));
        }
        int size = pool.size();
        var results = new ArrayList<Result>();
        for (var variant : variants) {
            var entrants = new ArrayList<>(field);
            entrants.add(Contestant.neutral(profile, catalog, variant.deck(), budget, variant.label()));
            var tally = new RoundRobin(engine, entrants, progress).run(games, seed, _ -> {
            }, (i, j) -> j == size && !pool.get(i).id().equals(variant.deck().id()));
            double points = 0;
            int played = 0;
            var opponents = new ArrayList<Double>();
            var byDeck = new LinkedHashMap<String, Double>();
            for (int i = 0; i < size; i++) {
                int n = tally.games()[size][i];
                if (n == 0) {
                    continue;
                }
                double taken = tally.points()[size][i];
                points += taken;
                played += n;
                double rating = ratings.getOrDefault(pool.get(i).id(), 1500.0);
                for (int k = 0; k < n; k++) {
                    opponents.add(rating);
                }
                byDeck.put(pool.get(i).id(), taken / n);
            }
            results.add(new Result(variant.label(), points, played, performance(points, opponents), byDeck,
                    CalibrationMain.ratings(tally.cards().get(size))));
        }
        return results;
    }

    /// The rating whose expected score against `opponents` is `points`, with a win and a loss against
    /// their average added so it stays finite.
    static double performance(double points, List<Double> opponents) {
        double anchor = opponents.stream().mapToDouble(Double::doubleValue).average().orElse(1500);
        double low = -1000;
        double high = 4000;
        for (int i = 0; i < 80; i++) {
            double middle = (low + high) / 2;
            double expected = 2 * Elo.expected(middle, anchor);
            for (double opponent : opponents) {
                expected += Elo.expected(middle, opponent);
            }
            if (expected < points + 1) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return (low + high) / 2;
    }
}
