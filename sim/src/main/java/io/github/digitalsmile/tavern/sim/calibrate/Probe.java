package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.roster.character.NeutralProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.rating.Elo;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.sim.calibrate.progress.Progress;

import java.util.ArrayList;
import java.util.List;

/// How much stronger one Budget plays than another (ADR 0107): the neutral Profile with each, in mirror
/// matches on every given deck, both seats, so neither deck nor coin decides. It measures the rungs of
/// the [Ladder] before a round-robin spends hours on them.
public final class Probe {

    private final Engine engine;
    private final CardCatalog catalog;
    private final List<PredefinedDeck> decks;
    private final Progress progress;

    public Probe(Engine engine, CardCatalog catalog, List<PredefinedDeck> decks) {
        this(engine, catalog, decks, Progress.NONE);
    }

    /// A probe whose round-robins tell `progress` how far they have got.
    public Probe(Engine engine, CardCatalog catalog, List<PredefinedDeck> decks, Progress progress) {
        this.progress = progress;
        if (decks.isEmpty()) {
            throw new IllegalArgumentException("a probe needs a deck");
        }
        this.engine = engine;
        this.catalog = catalog;
        this.decks = List.copyOf(decks);
    }

    /// A probe's outcome.
    ///
    /// @param points   the points the first Budget took (a draw ½)
    /// @param games    the games that ended
    /// @param failures the games that broke
    public record Result(double points, int games, int failures) {

        /// The first Budget's score, `0..1`.
        public double score() {
            return games == 0 ? 0.5 : points / games;
        }

        /// The score as an Elo difference, a win and a loss added so it stays finite.
        public double elo() {
            return Elo.ofPoints(points, games);
        }

        /// One standard error of the [#elo], from the score's.
        public double error() {
            double p = Elo.smoothed(points, games);
            double score = Math.sqrt(p * (1 - p) / Math.max(1, games));
            return 400 / Math.log(10) * score / (p * (1 - p));
        }
    }

    /// `a` against `b`: `games` games on each deck (an even number keeps the seats even), from `seed`.
    public Result run(Budget a, Budget b, int games, long seed) {
        var profile = new NeutralProfile(catalog);
        var entrants = new ArrayList<Contestant>();
        for (var deck : decks) {
            entrants.add(Contestant.neutral(profile, catalog, deck, a, "a:" + deck.id()));
            entrants.add(Contestant.neutral(profile, catalog, deck, b, "b:" + deck.id()));
        }
        var tally = new RoundRobin(engine, entrants, progress).run(games, seed, _ -> {
        }, (i, j) -> i % 2 == 0 && j == i + 1);
        double points = 0;
        int played = 0;
        for (int i = 0; i < entrants.size(); i += 2) {
            points += tally.points()[i][i + 1];
            played += tally.games()[i][i + 1];
        }
        return new Result(points, played, tally.failures());
    }
}
