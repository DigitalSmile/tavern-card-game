package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/// Weights on card categories and keywords that keep a Character's built deck recognisable (game-flow 2.2,
/// `taste`; ADR 0181). Until a Character's file says otherwise, its taste is its Predefined deck's: the deck's
/// own cards suit it fully, and any other card by the share of the deck's main cards that have its
/// categories and keywords.
///
/// @param weights a weight from 0 to 1 by tag: a category as written, a keyword as `keyword:` and its key
/// @param cards   the cards (ids) that suit it fully
public record Taste(Map<String, Double> weights, Set<Integer> cards) {

    /// No preference.
    public static final Taste NONE = new Taste(Map.of(), Set.of());

    public Taste {
        weights = Map.copyOf(weights);
        cards = Set.copyOf(cards);
        weights.forEach((tag, weight) -> {
            if (weight < 0 || weight > 1) {
                throw new IllegalArgumentException(tag + " weighs " + weight);
            }
        });
    }

    /// The taste of `deck`: each tag's share of its main cards.
    public static Taste of(Deck deck) {
        var counts = new HashMap<String, Integer>();
        deck.cards().forEach(card -> tags(card).forEach(tag -> counts.merge(tag, 1, Integer::sum)));
        var weights = new HashMap<String, Double>();
        counts.forEach((tag, count) -> weights.put(tag, (double) count / deck.cards().size()));
        return new Taste(weights, deck.cards().stream().map(CardDef::id).collect(Collectors.toSet()));
    }

    /// How much `card` suits this taste: fully for one of its own cards, else the mean weight of its tags, 0
    /// for a card without any.
    public double of(CardDef card) {
        if (cards.contains(card.id())) {
            return 1;
        }
        var tags = tags(card);
        return tags.isEmpty() ? 0 : tags.stream().mapToDouble(tag -> weights.getOrDefault(tag, 0.0)).sum() / tags.size();
    }

    /// A card's tags: its categories and its keywords.
    static List<String> tags(CardDef card) {
        var tags = new ArrayList<>(card.categories());
        card.keywords().stream().sorted().forEach(keyword -> tags.add("keyword:" + keyword));
        return tags;
    }
}
