package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.roster.calibration.Calibration;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/// The card ratings a Deck builder ranks by (game-flow 3.3: "the average evaluation swing a card produced per
/// provision in the calibration logs, stored per archetype", ADR 0181). A card the archetype's deck never
/// held is rated at [#FOREIGN] of what it did on average in the decks that held it: it was measured among
/// other cards, and the best of hundreds of such means are lucky more than good. A card no deck held has no
/// measured worth and rates 0, below every card that helped.
///
/// @param calibration the ratings measured, by deck and card
public record CardRatings(Calibration calibration, Map<Integer, Double> means) {

    /// The weight of a rating measured only in other archetypes.
    public static final double FOREIGN = 0.5;

    public CardRatings {
        Objects.requireNonNull(calibration, "calibration");
        means = Map.copyOf(means);
    }

    /// The ratings of `calibration`.
    public static CardRatings of(Calibration calibration) {
        var sums = new HashMap<Integer, double[]>();
        calibration.cards().values().forEach(ratings -> ratings.forEach((card, rating) -> {
            var sum = sums.computeIfAbsent(card, _ -> new double[2]);
            sum[0] += rating;
            sum[1]++;
        }));
        var means = new HashMap<Integer, Double>();
        sums.forEach((card, sum) -> means.put(card, sum[0] / sum[1]));
        return new CardRatings(calibration, means);
    }

    /// The game's ratings.
    public static CardRatings standard() {
        return Standard.RATINGS;
    }

    private static final class Standard {
        static final CardRatings RATINGS = of(Calibration.standard());
    }

    /// The rating of `card` in the archetype of the deck `archetype`.
    public double of(String archetype, int card) {
        var measured = calibration.cards(archetype).get(card);
        return measured != null ? measured : FOREIGN * means.getOrDefault(card, 0.0);
    }

    /// Whether some deck's games measured `card`.
    public boolean measured(int card) {
        return means.containsKey(card);
    }
}
